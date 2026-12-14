package ru.realdocs.server;

import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import ru.realdocs.L;
import ru.realdocs.ModSounds;
import ru.realdocs.blockentity.ParcelLockerBE;
import ru.realdocs.data.MailCodec;
import ru.realdocs.data.NbtCodec;
import ru.realdocs.data.Tags;
import ru.realdocs.item.DocumentItem;
import ru.realdocs.item.EnvelopeItem;
import ru.realdocs.item.NewspaperItem;
import ru.realdocs.item.ParcelItem;
import ru.realdocs.item.PassportItem;
import ru.realdocs.model.MailModel;
import ru.realdocs.model.PassportModel;

/**
 * Server-side logic for the Postal Parcel Locker (Postamat):
 * deposit into 12 compartments, auto/custom 4-digit PIN, Passport one-click unlock,
 * COD payment enforcement, Vault collection, and Courier Drone direct delivery!
 */
public final class ParcelLockerService {
   private static final Random RNG = new Random();

   private ParcelLockerService() {
   }

   public static boolean fits(ItemStack s) {
      return !s.isEmpty() && (
         s.getItem() instanceof ParcelItem
         || s.getItem() instanceof EnvelopeItem
         || s.getItem() instanceof DocumentItem
         || s.getItem() instanceof NewspaperItem
         || s.getItem() instanceof PassportItem
      );
   }

   private static ParcelLockerBE at(ServerPlayer sp, BlockPos pos) {
      if (!(sp.level() instanceof ServerLevel sl) || !sl.isLoaded(pos)) return null;
      if (sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 81.0) return null;
      return sl.getBlockEntity(pos) instanceof ParcelLockerBE be ? be : null;
   }

   private static String genPin() {
      return String.format("%04d", 1000 + RNG.nextInt(9000));
   }

   /** Returns the verified holder name if the player is holding a genuine Passport in either hand. */
   private static String verifiedPassportHolder(ServerPlayer sp) {
      for (ItemStack s : new ItemStack[]{sp.getMainHandItem(), sp.getOffhandItem()}) {
         if (s.getItem() instanceof PassportItem) {
            DocService.VerifyResult vr = PassportService.verify(sp.server, s);
            if (vr.status() == DocService.Status.OK) {
               PassportModel p = NbtCodec.readPass(s);
               if (!p.holderName.isBlank()) return p.holderName;
            }
         }
      }
      return "";
   }

   public static void open(ServerPlayer sp, BlockPos pos) {
      ParcelLockerBE be = at(sp, pos);
      if (be == null) return;
      BureauService.sendNames(sp);
      sendState(sp, pos, be);
   }

   public static void sendState(ServerPlayer sp, BlockPos pos, ParcelLockerBE be) {
      String me = sp.getGameProfile().getName();
      String meUuid = sp.getUUID().toString();
      String passHolder = verifiedPassportHolder(sp);
      boolean isOwner = be.isOwner(sp);
      boolean canAdmin = be.canUse(sp);

      CompoundTag out = new CompoundTag();
      out.putLong("Pos", pos.asLong());
      out.putString("Code", be.code);
      out.putString("Owner", be.ownerName);
      out.putString("Members", be.membersText());
      out.putBoolean("Locked", be.locked);
      out.putBoolean("IsOwner", isOwner);
      out.putBoolean("CanAdmin", canAdmin);
      out.putString("PassHolder", passHolder);

      ListTag cl = new ListTag();
      for (int i = 0; i < ParcelLockerBE.CELL_COUNT; i++) {
         ParcelLockerBE.Cell c = be.cells[i];
         CompoundTag ct = new CompoundTag();
         ct.putInt("Idx", i);
         boolean occ = !c.item.isEmpty();
         ct.putBoolean("Occ", occ);
         if (occ) {
            boolean isMine = !c.recipient.isEmpty() && (c.recipient.equalsIgnoreCase(me) || (!passHolder.isEmpty() && c.recipient.equalsIgnoreCase(passHolder)));
            boolean isSender = c.senderUuid.equals(meUuid);
            ct.putString("Item", L.s(c.item.getHoverName()));
            ct.putString("To", c.recipient);
            ct.putString("From", c.senderName);
            ct.putBoolean("Mine", isMine);
            ct.putBoolean("CanPass", !passHolder.isEmpty() && c.recipient.equalsIgnoreCase(passHolder));
            ct.putBoolean("Sender", isSender);
            if (isSender || isOwner) {
               ct.putString("Pin", c.pin);
            }
            if (FeeUtil.active(c.codItem, c.codCount)) {
               ct.putString("CodItem", c.codItem);
               ct.putInt("CodCnt", c.codCount);
               ct.putString("CodText", FeeUtil.format(c.codItem, c.codCount));
            }
         }
         cl.add(ct);
      }
      out.put("Cells", cl);

      // Depositable items in player's inventory
      ListTag invList = new ListTag();
      Inventory inv = sp.getInventory();
      for (int i = 0; i < 36; i++) {
         ItemStack s = inv.getItem(i);
         if (fits(s)) {
            CompoundTag e = new CompoundTag();
            e.putInt("Slot", i);
            e.putString("Name", L.s(s.getHoverName()));
            String autoTo = "";
            String autoCodItem = "";
            int autoCodCnt = 0;
            if (s.getItem() instanceof ParcelItem) {
               CompoundTag pt = Tags.element(s, ParcelItem.TAG);
               if (pt != null) {
                  autoTo = pt.getString("To");
                  autoCodItem = pt.getString("CodItem");
                  autoCodCnt = pt.getInt("CodCnt");
               }
            } else if (s.getItem() instanceof EnvelopeItem) {
               MailModel m = MailCodec.readMail(s);
               autoTo = m.to == null ? "" : m.to;
            }
            e.putString("To", autoTo);
            e.putString("CodItem", autoCodItem);
            e.putInt("CodCnt", autoCodCnt);
            invList.add(e);
         }
      }
      out.put("Inv", invList);

      // Pending COD payouts belonging to this player (or all payouts if owner)
      int myPayoutCount = 0;
      StringBuilder paySummary = new StringBuilder();
      for (Map.Entry<String, ParcelLockerBE.CodPayout> e : be.payouts.entrySet()) {
         String k = e.getKey();
         String baseKey = k.contains("#") ? k.substring(0, k.indexOf('#')) : k;
         if (baseKey.equals(meUuid) || (isOwner && baseKey.equals("owner"))) {
            myPayoutCount += e.getValue().count;
            if (!paySummary.isEmpty()) paySummary.append(", ");
            paySummary.append(FeeUtil.format(e.getValue().itemId, e.getValue().count));
         }
      }
      out.putInt("MyPayouts", myPayoutCount);
      out.putString("PayoutText", paySummary.toString());
      BureauService.send(sp, "locker", out);
   }

   public static void handle(ServerPlayer sp, String action, CompoundTag t) {
      BlockPos pos = BlockPos.of(t.getLong("Pos"));
      ParcelLockerBE be = at(sp, pos);
      if (be == null) return;
      ServerLevel sl = (ServerLevel)sp.level();

      switch (action) {
         case "locker_put": {
            if (be.locked && !be.canUse(sp)) {
               DocService.err(sp, L.k("Почтомат заперт для загрузки. Владелец: ") + be.ownerName);
               sl.playSound(null, pos, (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.BLOCKS, 0.85F, 1.0F);
               return;
            }
            int cellIdx = t.contains("Cell") ? t.getInt("Cell") : be.findFreeCell();
            if (cellIdx < 0 || cellIdx >= ParcelLockerBE.CELL_COUNT || !be.cells[cellIdx].item.isEmpty()) {
               cellIdx = be.findFreeCell();
            }
            if (cellIdx < 0) {
               DocService.err(sp, L.k("Все 12 ячеек почтомата заняты."));
               sl.playSound(null, pos, (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.BLOCKS, 0.85F, 1.0F);
               return;
            }
            int slot = t.getInt("Slot");
            if (slot < 0 || slot >= 36) return;
            ItemStack src = sp.getInventory().getItem(slot);
            if (!fits(src)) {
               DocService.err(sp, L.k("В почтомат можно положить посылку, письмо, документ, газету или паспорт."));
               return;
            }
            String to = DocService.clean(t.getString("To"), 32, false);
            String pin = t.getString("Pin").replaceAll("[^0-9]", "");
            if (pin.length() != 4) {
               pin = genPin();
            }
            String codItem = FeeUtil.cleanItem(t.getString("CodItem"));
            int codCnt = Math.max(0, Math.min(256, t.getInt("CodCnt")));
            if (codCnt > 0 && FeeUtil.resolve(codItem) == net.minecraft.world.item.Items.AIR) {
               DocService.err(sp, L.k("Неверный ID предмета оплаты: ") + codItem);
               return;
            }
            ItemStack one = src.split(1);
            ParcelLockerBE.Cell cell = be.cells[cellIdx];
            cell.item = one;
            cell.recipient = to;
            cell.senderUuid = sp.getUUID().toString();
            cell.senderName = sp.getGameProfile().getName();
            cell.pin = pin;
            cell.codItem = codCnt > 0 ? codItem : "";
            cell.codCount = codCnt;
            cell.time = System.currentTimeMillis();
            be.sync();

            sl.playSound(null, pos, (SoundEvent)ModSounds.LOCKER.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
            String cellTag = String.format("#%02d", cellIdx + 1);
            DocService.ok(sp, L.k("Загружено в ячейку ") + cellTag + L.k(" · ПИН: ") + pin);

            if (!to.isBlank()) {
               String[] found = BureauService.findPlayer(sp.server, to);
               if (found != null) {
                  String codMsg = codCnt > 0 ? L.k(" · К оплате: ") + FeeUtil.format(codItem, codCnt) : "";
                  BureauService.tell(
                     sp.server,
                     found[0],
                     L.k("Вам посылка в почтомате «") + be.code + L.k("» (ячейка ") + cellTag + L.k(", ПИН: ") + pin + ")" + codMsg
                  );
               }
            }
            sendState(sp, pos, be);
            break;
         }
         case "locker_take_pin":
         case "locker_take_pass":
         case "locker_take_owner": {
            int idx = t.getInt("Cell");
            String enteredPin = t.getString("Pin").replaceAll("[^0-9]", "");
            if ("locker_take_pin".equals(action) && (idx < 0 || idx >= ParcelLockerBE.CELL_COUNT)) {
               // Find matching cell by PIN automatically!
               for (int i = 0; i < ParcelLockerBE.CELL_COUNT; i++) {
                  if (!be.cells[i].item.isEmpty() && be.cells[i].pin.equals(enteredPin)) {
                     idx = i;
                     break;
                  }
               }
            }
            if (idx < 0 || idx >= ParcelLockerBE.CELL_COUNT || be.cells[idx].item.isEmpty()) {
               sl.playSound(null, pos, (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
               DocService.err(sp, L.k("Неверный ПИН-код или ячейка пуста."));
               sendState(sp, pos, be);
               return;
            }
            ParcelLockerBE.Cell cell = be.cells[idx];
            String meUuid = sp.getUUID().toString();
            boolean bypassCod = false;
            if ("locker_take_pin".equals(action)) {
               if (!cell.pin.equals(enteredPin)) {
                  sl.playSound(null, pos, (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
                  DocService.err(sp, L.k("Неверный ПИН-код!"));
                  sendState(sp, pos, be);
                  return;
               }
               bypassCod = cell.senderUuid.equals(meUuid);
            } else if ("locker_take_pass".equals(action)) {
               String holder = verifiedPassportHolder(sp);
               if (holder.isEmpty() || !cell.recipient.equalsIgnoreCase(holder)) {
                  sl.playSound(null, pos, (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
                  DocService.err(sp, L.k("Возьмите свой подлинный паспорт в руку для выдачи из ячейки."));
                  sendState(sp, pos, be);
                  return;
               }
               bypassCod = cell.senderUuid.equals(meUuid);
            } else {
               // locker_take_owner / sender recall
               if (!be.isOwner(sp) && !cell.senderUuid.equals(meUuid)) {
                  sl.playSound(null, pos, (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
                  return;
               }
               bypassCod = true;
            }

            // Enforce COD payment unless recalled by sender/owner
            if (!bypassCod && FeeUtil.active(cell.codItem, cell.codCount)) {
               if (!FeeUtil.charge(sp, cell.codItem, cell.codCount)) {
                  sl.playSound(null, pos, (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
                  DocService.err(sp, L.k("Недостаточно средств для наложенного платежа: ") + FeeUtil.format(cell.codItem, cell.codCount));
                  sendState(sp, pos, be);
                  return;
               }
               sl.playSound(null, pos, (SoundEvent)ModSounds.CASH.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
               String payKey = !cell.senderUuid.isEmpty() ? cell.senderUuid : "owner";
               be.addPayout(payKey, cell.codItem, cell.codCount);
               if (!cell.senderUuid.isEmpty()) {
                  BureauService.tell(
                     sp.server,
                     cell.senderUuid,
                     L.k("Оплачен наложенный платёж в почтомате «") + be.code + L.k("»: ")
                        + FeeUtil.format(cell.codItem, cell.codCount) + L.k(" (от ") + sp.getGameProfile().getName() + ")"
                  );
               }
            }

            ItemStack out = cell.item.copy();
            cell.clear();
            be.sync();
            PaperService.give(sp, out);
            sl.playSound(null, pos, (SoundEvent)ModSounds.READER_OK.get(), SoundSource.BLOCKS, 0.85F, 1.05F);
            sl.playSound(null, pos, (SoundEvent)ModSounds.LOCKER.get(), SoundSource.BLOCKS, 0.85F, 1.12F);
            DocService.ok(sp, L.k("Ячейка ") + String.format("#%02d", idx + 1) + L.k(" открыта — получено: ") + L.s(out.getHoverName()));
            sendState(sp, pos, be);
            break;
         }
         case "locker_collect": {
            String meUuid = sp.getUUID().toString();
            boolean isOwner = be.isOwner(sp);
            int total = 0;
            java.util.Iterator<Map.Entry<String, ParcelLockerBE.CodPayout>> it = be.payouts.entrySet().iterator();
            while (it.hasNext()) {
               Map.Entry<String, ParcelLockerBE.CodPayout> e = it.next();
               String k = e.getKey();
               String baseKey = k.contains("#") ? k.substring(0, k.indexOf('#')) : k;
               if (baseKey.equals(meUuid) || (isOwner && baseKey.equals("owner"))) {
                  FeeUtil.giveCurrency(sp, e.getValue().itemId, e.getValue().count);
                  total += e.getValue().count;
                  it.remove();
               }
            }
            if (total > 0) {
               be.sync();
               sl.playSound(null, pos, (SoundEvent)ModSounds.CASH.get(), SoundSource.BLOCKS, 0.95F, 1.05F);
               DocService.ok(sp, L.k("Получена выручка из кассы почтомата!"));
            }
            sendState(sp, pos, be);
            break;
         }
         case "locker_save": {
            if (!be.isOwner(sp)) return;
            String code = DocService.clean(t.getString("Code"), 20, false);
            if (!code.isBlank()) be.code = code;
            be.setMembers(t.getString("Members"));
            be.locked = t.getBoolean("Locked");
            be.sync();
            DocService.ok(sp, L.k("Настройки почтомата сохранены: ") + be.code);
            sendState(sp, pos, be);
            break;
         }
      }
   }

   /** Lists all registered Parcel Lockers in this dimension (persisted across chunk unloads, live-synced when loaded). */
   public static java.util.List<ru.realdocs.data.OfficeData.LockerRef> listLockersIn(ServerLevel sl) {
      String dim = sl.dimension().location().toString();
      ru.realdocs.data.OfficeData od = ru.realdocs.data.OfficeData.get(sl.getServer());
      // Ensure all currently loaded Parcel Lockers are synced into OfficeData
      Set<BlockPos> loaded = ParcelLockerBE.loadedIn(sl.dimension());
      if (loaded != null) {
         for (BlockPos p : loaded) {
            if (sl.isLoaded(p) && sl.getBlockEntity(p) instanceof ParcelLockerBE be) {
               od.putLocker(dim, p.asLong(), be.code, be.ownerName, be.countFreeCells());
            }
         }
      }
      java.util.List<ru.realdocs.data.OfficeData.LockerRef> res = new java.util.ArrayList<>();
      java.util.List<String> stale = new java.util.ArrayList<>();
      for (Map.Entry<String, ru.realdocs.data.OfficeData.LockerRef> e : od.lockers.entrySet()) {
         ru.realdocs.data.OfficeData.LockerRef lr = e.getValue();
         if (!lr.dim.equals(dim)) continue;
         BlockPos bp = BlockPos.of(lr.posLong);
         if (sl.isLoaded(bp)) {
            if (sl.getBlockEntity(bp) instanceof ParcelLockerBE be) {
               lr.code = be.code;
               lr.ownerName = be.ownerName;
               lr.freeCells = be.countFreeCells();
            } else {
               stale.add(e.getKey());
               continue;
            }
         }
         res.add(lr);
      }
      if (!stale.isEmpty()) {
         for (String k : stale) od.lockers.remove(k);
         od.setDirty();
      }
      res.sort(java.util.Comparator.comparing(a -> a.code, String.CASE_INSENSITIVE_ORDER));
      return res;
   }

   /** Finds the BlockPos of any Parcel Locker by code (e.g. "POST-01" or "#POST-01"), even in unloaded chunks. */
   public static BlockPos findLockerPos(ServerLevel sl, String code) {
      if (code == null || code.isBlank()) return null;
      String q = code.trim();
      if (q.startsWith("#")) q = q.substring(1).trim();
      for (ru.realdocs.data.OfficeData.LockerRef lr : listLockersIn(sl)) {
         if (lr.code.equalsIgnoreCase(q)) {
            return BlockPos.of(lr.posLong);
         }
      }
      return null;
   }

   /** Finds a Parcel Locker by code in a server level (auto-loads its chunk if needed for Courier Drone delivery!). */
   public static ParcelLockerBE findByCode(ServerLevel sl, String code) {
      BlockPos p = findLockerPos(sl, code);
      if (p == null) return null;
      if (sl.getBlockEntity(p) instanceof ParcelLockerBE be) {
         return be;
      }
      ru.realdocs.data.OfficeData.get(sl.getServer()).removeLocker(sl.dimension().location().toString(), p.asLong());
      return null;
   }

   /** Deposits cargo from a flying Courier Drone straight into an open Parcel Locker compartment! */
   public static boolean deliverFromDrone(ServerLevel sl, ParcelLockerBE be, ItemStack cargo, String recipient, String senderUuid, String senderName) {
      int idx = be.findFreeCell();
      if (idx < 0) return false;
      String pin = genPin();
      String codItem = "";
      int codCnt = 0;
      if (cargo.getItem() instanceof ParcelItem) {
         CompoundTag pt = Tags.element(cargo, ParcelItem.TAG);
         if (pt != null) {
            codItem = pt.getString("CodItem");
            codCnt = pt.getInt("CodCnt");
            if (recipient == null || recipient.isBlank()) recipient = pt.getString("To");
         }
      }
      ParcelLockerBE.Cell cell = be.cells[idx];
      cell.item = cargo.copy();
      cell.recipient = recipient == null ? "" : recipient;
      cell.senderUuid = senderUuid == null ? "" : senderUuid;
      cell.senderName = senderName == null ? "" : senderName;
      cell.pin = pin;
      cell.codItem = codCnt > 0 ? codItem : "";
      cell.codCount = codCnt;
      cell.time = System.currentTimeMillis();
      be.sync();
      sl.playSound(null, be.getBlockPos(), (SoundEvent)ModSounds.LOCKER.get(), SoundSource.BLOCKS, 0.9F, 1.0F);

      String cellTag = String.format("#%02d", idx + 1);
      if (!cell.recipient.isBlank()) {
         String[] found = BureauService.findPlayer(sl.getServer(), cell.recipient);
         if (found != null) {
            String codMsg = codCnt > 0 ? L.k(" · К оплате: ") + FeeUtil.format(codItem, codCnt) : "";
            BureauService.tell(
               sl.getServer(),
               found[0],
               "✈ " + L.k("Курьер-дрон доставил груз в почтомат «") + be.code + L.k("» (ячейка ") + cellTag + L.k(", ПИН: ") + pin + ")" + codMsg
            );
         }
      }
      if (!cell.senderUuid.isBlank()) {
         BureauService.tell(
            sl.getServer(),
            cell.senderUuid,
            "✈ " + L.k("Дрон загрузил груз в почтомат «") + be.code + L.k("» (ячейка ") + cellTag + L.k(", ПИН: ") + pin + ")"
         );
      }
      return true;
   }
}
