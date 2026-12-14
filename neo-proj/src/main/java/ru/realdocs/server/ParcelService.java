package ru.realdocs.server;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import ru.realdocs.L;
import ru.realdocs.ModItems;
import ru.realdocs.ModSounds;
import ru.realdocs.Plat;
import ru.realdocs.data.DocStore;
import ru.realdocs.data.Tags;
import ru.realdocs.item.ParcelItem;
import ru.realdocs.model.MailModel;

/**
 * Server-side logic for mail parcels: packing items with slot/weight limits, wax-seal tamper protection,
 * sending through mailboxes, and unsealing on delivery.
 */
public final class ParcelService {
   private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   public static final int MAX_SLOTS = 6;
   public static final int MAX_WEIGHT = 64;

   private ParcelService() {
   }

   public static int itemWeight(ItemStack s) {
      if (s.isEmpty()) return 0;
      int ms = Math.max(1, s.getMaxStackSize());
      int per = ms <= 1 ? 16 : (ms <= 16 ? 4 : 1);
      return per * s.getCount();
   }

   public static boolean allowedInside(ItemStack s) {
      if (s.isEmpty()) return false;
      if (s.getItem() instanceof ParcelItem || s.getItem() instanceof BundleItem) return false;
      if (s.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock) return false;
      return true;
   }

   public static List<ItemStack> readItems(ItemStack parcel, ServerPlayer sp) {
      List<ItemStack> out = new ArrayList<>();
      CompoundTag t = Tags.element(parcel, ParcelItem.TAG);
      if (t != null) {
         ListTag l = t.getList("Items", 10);
         for (int i = 0; i < l.size(); i++) {
            ItemStack s = Plat.loadStack(l.getCompound(i), sp.level());
            if (!s.isEmpty()) {
               out.add(s);
            }
         }
      }
      return out;
   }

   public static int totalWeight(List<ItemStack> items) {
      int w = 0;
      for (ItemStack s : items) {
         w += itemWeight(s);
      }
      return w;
   }

   private static void writeItems(ItemStack parcel, List<ItemStack> items, ServerPlayer sp) {
      ListTag l = new ListTag();
      for (ItemStack s : items) {
         if (!s.isEmpty()) {
            l.add(Plat.saveStack(s, sp.level()));
         }
      }
      int w = totalWeight(items);
      Tags.update(parcel, root -> {
         CompoundTag p = root.contains(ParcelItem.TAG, 10) ? root.getCompound(ParcelItem.TAG) : new CompoundTag();
         p.put("Items", l);
         p.putInt("Weight", w);
         root.put(ParcelItem.TAG, p);
      });
   }

   private static String computeHash(DocStore store, CompoundTag p, List<ItemStack> items) {
      StringBuilder sb = new StringBuilder("PARCEL1;");
      sb.append(p.getString("To")).append(';').append(p.getString("From")).append(';')
         .append(p.getString("Note")).append(';').append(p.getString("Sealer")).append(';')
         .append(p.getString("SealDate")).append(';').append(p.getInt("Wax")).append(';');
      if (p.getInt("CodCnt") > 0) {
         sb.append("COD:").append(p.getString("CodItem")).append('x').append(p.getInt("CodCnt")).append(';');
      }
      for (ItemStack s : items) {
         sb.append(BuiltInRegistries.ITEM.getKey(s.getItem())).append('x').append(s.getCount()).append(';');
      }
      return store.hmac(sb.toString());
   }

   public static void open(ServerPlayer sp, InteractionHand hand) {
      ItemStack held = sp.getItemInHand(hand);
      if (!(held.getItem() instanceof ParcelItem)) {
         return;
      }
      sendState(sp, hand, held);
   }

   public static void sendState(ServerPlayer sp, InteractionHand hand, ItemStack parcel) {
      CompoundTag p = Tags.element(parcel, ParcelItem.TAG);
      if (p == null) {
         p = new CompoundTag();
      }
      List<ItemStack> packed = readItems(parcel, sp);
      CompoundTag out = new CompoundTag();
      out.putBoolean("Offhand", hand == InteractionHand.OFF_HAND);
      out.putInt("State", p.getInt("State"));
      out.putString("To", p.getString("To"));
      out.putString("From", p.getString("From").isEmpty() ? sp.getGameProfile().getName() : p.getString("From"));
      out.putString("Note", p.getString("Note"));
      out.putInt("Wax", p.getInt("Wax"));
      out.putString("Sealer", p.getString("Sealer"));
      out.putString("SealDate", p.getString("SealDate"));
      out.putString("BrokenBy", p.getString("BrokenBy"));
      out.putString("BrokenDate", p.getString("BrokenDate"));
      String codItem = p.contains("CodItem") ? p.getString("CodItem") : FeeUtil.DEFAULT_ITEM;
      int codCnt = Math.max(0, p.getInt("CodCnt"));
      out.putString("CodItem", codItem);
      out.putInt("CodCnt", codCnt);
      out.putString("CodText", codCnt > 0 ? FeeUtil.format(codItem, codCnt) : "");
      out.putBoolean("IsSender", sp.getUUID().toString().equals(p.getString("CodSenderUuid")));
      out.putInt("Weight", totalWeight(packed));
      out.putInt("MaxWeight", MAX_WEIGHT);
      out.putInt("MaxSlots", MAX_SLOTS);
      if (p.getInt("State") == ParcelItem.SEALED) {
         String h = computeHash(DocStore.get(sp.server), p, packed);
         out.putBoolean("Intact", DocStore.safeEquals(h, p.getString("Hash")));
      }

      ListTag pl = new ListTag();
      for (ItemStack s : packed) {
         CompoundTag e = new CompoundTag();
         e.putString("Name", L.s(s.getHoverName()));
         e.putInt("Count", s.getCount());
         e.putInt("Weight", itemWeight(s));
         pl.add(e);
      }
      out.put("Packed", pl);

      // Include player's packable inventory items so they can click to pack directly!
      ListTag invList = new ListTag();
      Inventory inv = sp.getInventory();
      int heldSlot = hand == InteractionHand.MAIN_HAND ? inv.selected : -1;
      for (int i = 0; i < 36; i++) {
         if (i == heldSlot) continue;
         ItemStack s = inv.getItem(i);
         if (allowedInside(s)) {
            CompoundTag e = new CompoundTag();
            e.putInt("Slot", i);
            e.putString("Name", L.s(s.getHoverName()));
            e.putInt("Count", s.getCount());
            e.putInt("Weight", itemWeight(s));
            invList.add(e);
         }
      }
      out.put("Inv", invList);
      java.util.List<ru.realdocs.model.PostageStampModel.Placed> placed = ru.realdocs.model.PostageStampModel.readPlacedList(
         p, "PStamps", Tags.element(parcel, "PostageStamp")
      );
      out.put("PStamps", ru.realdocs.model.PostageStampModel.writePlacedList(placed));

      ListTag invStamps = new ListTag();
      for (int i = 0; i < 36; i++) {
         ItemStack s = inv.getItem(i);
         if (s.getItem() instanceof ru.realdocs.item.PostageStampItem) {
            CompoundTag stTag = Tags.element(s, ru.realdocs.item.PostageStampItem.TAG);
            if (stTag != null && !stTag.getString("Name").isBlank()) {
               CompoundTag e = new CompoundTag();
               e.putInt("Slot", i);
               e.put("Stamp", stTag.copy());
               invStamps.add(e);
            }
         }
      }
      out.put("InvStamps", invStamps);
      BureauService.send(sp, "parcel", out);
   }

   public static void handle(ServerPlayer sp, String action, CompoundTag t) {
      InteractionHand hand = t.getBoolean("Offhand") ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
      ItemStack parcel = sp.getItemInHand(hand);
      if (!(parcel.getItem() instanceof ParcelItem)) {
         return;
      }
      CompoundTag cur = Tags.element(parcel, ParcelItem.TAG);
      int state = cur == null ? ParcelItem.OPEN : cur.getInt("State");

      switch (action) {
         case "parcel_save": {
            if (state != ParcelItem.OPEN) return;
            String to = DocService.clean(t.getString("To"), 32, false);
            String note = DocService.clean(t.getString("Note"), 120, false);
            int wax = Math.max(0, Math.min(MailModel.WAX_RGB.length - 1, t.getInt("Wax")));
            String codItem = FeeUtil.cleanItem(t.getString("CodItem"));
            int codCnt = Math.max(0, Math.min(256, t.getInt("CodCnt")));
            Tags.update(parcel, root -> {
               CompoundTag p = root.contains(ParcelItem.TAG, 10) ? root.getCompound(ParcelItem.TAG) : new CompoundTag();
               p.putString("To", to);
               p.putString("From", sp.getGameProfile().getName());
               p.putString("Note", note);
               p.putInt("Wax", wax);
               p.putString("CodItem", codItem.isEmpty() ? FeeUtil.DEFAULT_ITEM : codItem);
               p.putInt("CodCnt", codCnt);
               p.putString("CodSenderUuid", sp.getUUID().toString());
               root.put(ParcelItem.TAG, p);
            });
            sendState(sp, hand, parcel);
            break;
         }
         case "parcel_pack": {
            if (state != ParcelItem.OPEN) {
               DocService.err(sp, L.k("Запечатанную посылку уже нельзя изменить."));
               return;
            }
            int slot = t.getInt("Slot");
            Inventory inv = sp.getInventory();
            int heldSlot = hand == InteractionHand.MAIN_HAND ? inv.selected : -1;
            if (slot < 0 || slot >= 36 || slot == heldSlot) return;
            ItemStack src = inv.getItem(slot);
            if (!allowedInside(src)) {
               DocService.err(sp, L.k("Этот предмет нельзя упаковать в посылку."));
               return;
            }
            List<ItemStack> items = readItems(parcel, sp);
            if (items.size() >= MAX_SLOTS) {
               DocService.err(sp, L.k("В посылке уже максимум слотов (") + MAX_SLOTS + ").");
               return;
            }
            int wCur = totalWeight(items);
            int wAdd = itemWeight(src);
            if (wCur + wAdd > MAX_WEIGHT) {
               DocService.err(sp, L.k("Превышен лимит веса посылки (") + (wCur + wAdd) + "/" + MAX_WEIGHT + ").");
               return;
            }
            items.add(src.copy());
            inv.setItem(slot, ItemStack.EMPTY);
            writeItems(parcel, items, sp);
            sp.level().playSound(null, sp.blockPosition(), (SoundEvent)ModSounds.PAPER.get(), SoundSource.PLAYERS, 0.7F, 1.15F);
            sendState(sp, hand, parcel);
            break;
         }
         case "parcel_unpack_slot": {
            if (state != ParcelItem.OPEN) {
               DocService.err(sp, L.k("Сначала вскройте пломбу посылки."));
               return;
            }
            int idx = t.getInt("Index");
            List<ItemStack> items = readItems(parcel, sp);
            if (idx >= 0 && idx < items.size()) {
               ItemStack out = items.remove(idx);
               writeItems(parcel, items, sp);
               PaperService.give(sp, out);
               sp.level().playSound(null, sp.blockPosition(), (SoundEvent)ModSounds.PAPER.get(), SoundSource.PLAYERS, 0.7F, 0.95F);
            }
            sendState(sp, hand, parcel);
            break;
         }
         case "parcel_seal": {
            if (state != ParcelItem.OPEN) {
               DocService.err(sp, L.k("Посылка уже запечатана или вскрыта."));
               return;
            }
            String to = DocService.clean(t.getString("To"), 32, false);
            String note = DocService.clean(t.getString("Note"), 120, false);
            int wax = Math.max(0, Math.min(MailModel.WAX_RGB.length - 1, t.getInt("Wax")));
            if (to.isBlank()) {
               DocService.err(sp, L.k("Укажите ник получателя."));
               return;
            }
            List<ItemStack> items = readItems(parcel, sp);
            if (items.isEmpty()) {
               DocService.err(sp, L.k("Положите хотя бы один предмет в посылку."));
               return;
            }
            boolean free = sp.getAbilities().instabuild;
            if (!free && PaperService.count(sp, ModItems.SEALING_WAX.get()) < 1) {
               DocService.err(sp, L.k("Нужен сургуч в инвентаре."));
               return;
            }
            if (!free) {
               PaperService.take(sp, ModItems.SEALING_WAX.get(), 1);
            }
            String today = LocalDate.now().format(DATE);
            String codItem = FeeUtil.cleanItem(t.getString("CodItem"));
            int codCnt = Math.max(0, Math.min(256, t.getInt("CodCnt")));
            DocStore store = DocStore.get(sp.server);
            Tags.update(parcel, root -> {
               CompoundTag p = root.contains(ParcelItem.TAG, 10) ? root.getCompound(ParcelItem.TAG) : new CompoundTag();
               p.putInt("State", ParcelItem.SEALED);
               p.putString("To", to);
               p.putString("From", sp.getGameProfile().getName());
               p.putString("Note", note);
               p.putInt("Wax", wax);
               p.putString("Sealer", sp.getGameProfile().getName());
               p.putString("SealDate", today);
               p.putString("CodItem", codItem.isEmpty() ? FeeUtil.DEFAULT_ITEM : codItem);
               p.putInt("CodCnt", codCnt);
               p.putString("CodSenderUuid", sp.getUUID().toString());
               p.putInt("Weight", totalWeight(items));
               p.putString("Hash", computeHash(store, p, items));
               root.put(ParcelItem.TAG, p);
            });
            sp.level().playSound(null, sp.blockPosition(), (SoundEvent)ModSounds.STAMP.get(), SoundSource.PLAYERS, 0.9F, 0.85F);
            DocService.ok(sp, L.k("Посылка запечатана сургучом! Отправьте её через почтовый ящик."));
            sendState(sp, hand, parcel);
            break;
         }
         case "parcel_unseal": {
            if (state != ParcelItem.SEALED) {
               DocService.err(sp, L.k("Посылка не запечатана."));
               return;
            }
            if (cur != null) {
               String codItem = cur.getString("CodItem");
               int codCnt = cur.getInt("CodCnt");
               String senderUuid = cur.getString("CodSenderUuid");
               if (FeeUtil.active(codItem, codCnt) && !sp.getUUID().toString().equals(senderUuid)) {
                  if (!FeeUtil.charge(sp, codItem, codCnt)) {
                     sp.level().playSound(null, sp.blockPosition(), (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.PLAYERS, 0.85F, 1.0F);
                     DocService.err(sp, L.k("Требуется наложенный платёж: ") + FeeUtil.format(codItem, codCnt));
                     return;
                  }
                  sp.level().playSound(null, sp.blockPosition(), (SoundEvent)ModSounds.CASH.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
                  if (!senderUuid.isEmpty()) {
                     FeeUtil.deliverCurrency(sp.server, senderUuid, codItem, codCnt, sp.getGameProfile().getName());
                     BureauService.tell(sp.server, senderUuid,
                        L.k("Наложенный платёж оплачен игроком ") + sp.getGameProfile().getName() + ": " + FeeUtil.format(codItem, codCnt));
                  }
               }
            }
            List<ItemStack> items = readItems(parcel, sp);
            String today = LocalDate.now().format(DATE);
            for (ItemStack s : items) {
               PaperService.give(sp, s);
            }
            items.clear();
            writeItems(parcel, items, sp);
            Tags.update(parcel, root -> {
               CompoundTag p = root.contains(ParcelItem.TAG, 10) ? root.getCompound(ParcelItem.TAG) : new CompoundTag();
               p.putInt("State", ParcelItem.BROKEN);
               p.putString("BrokenBy", sp.getGameProfile().getName());
               p.putString("BrokenDate", today);
               root.put(ParcelItem.TAG, p);
            });
            sp.level().playSound(null, sp.blockPosition(), (SoundEvent)ModSounds.PAPER.get(), SoundSource.PLAYERS, 0.95F, 0.75F);
            DocService.ok(sp, L.k("Сургучная пломба сломана, содержимое посылки получено!"));
            sendState(sp, hand, parcel);
            break;
         }
      }
   }

   /** Sends the sealed parcel in the player's main hand to a single player via the mailbox network. */
   public static void sendFromMailbox(ServerPlayer sp) {
      ItemStack held = sp.getMainHandItem();
      if (!(held.getItem() instanceof ParcelItem)) {
         return;
      }
      CompoundTag p = Tags.element(held, ParcelItem.TAG);
      if (p == null || p.getInt("State") != ParcelItem.SEALED) {
         DocService.err(sp, L.k("Сначала упакуйте и запечатайте посылку сургучом (ПКМ с коробкой)."));
         return;
      }
      String to = p.getString("To").trim();
      if (to.isEmpty() || to.startsWith("@") || to.contains(",")) {
         DocService.err(sp, L.k("Посылку с предметами можно отправить только одному конкретному игроку."));
         return;
      }
      MinecraftServer server = sp.server;
      String[] target = BureauService.findPlayer(server, to);
      if (target == null) {
         DocService.err(sp, L.k("Игрок «") + to + L.k("» ни разу не заходил на сервер — посылка не отправлена."));
         return;
      }
      DocStore store = DocStore.get(server);
      if (MailService.box(store, target[0]).size() >= MailService.MAX_BOX) {
         DocService.err(sp, L.k("Почтовый ящик получателя переполнен: ") + target[1] + ".");
         return;
      }

      ItemStack sent = held.split(1);
      String from = p.getString("From").isEmpty() ? sp.getGameProfile().getName() : p.getString("From");
      int count = p.getList("Items", 10).size();
      String what = L.k("Посылка (") + count + ")";

      CompoundTag entry = new CompoundTag();
      entry.put("Item", Plat.saveStack(sent, sp.level()));
      entry.putString("From", from);
      entry.putLong("Time", System.currentTimeMillis());
      entry.putString("Rcpt", ListService.receipt(sp, target[1], what));
      entry.putString("RcptFrom", sp.getUUID().toString());
      MailService.box(store, target[0]).add(entry);
      store.setDirty();

      ServerPlayer online = BureauService.online(server, target[0]);
      if (online != null) {
         MailService.notifyNew(online, from);
      }
      sp.level().playSound(null, sp.blockPosition(), (SoundEvent)ModSounds.PAPER.get(), SoundSource.BLOCKS, 0.9F, 0.9F);
      DocService.ok(sp, L.k("Посылка отправлена игроку ") + target[1] + ".");
      AdvService.onParcelSent(sp);
      AdvService.onMailSent(sp, 1);
   }
}
