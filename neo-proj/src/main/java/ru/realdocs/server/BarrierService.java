package ru.realdocs.server;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import ru.realdocs.L;
import ru.realdocs.ModSounds;
import ru.realdocs.block.AlarmBlock;
import ru.realdocs.block.BarrierGateBlock;
import ru.realdocs.blockentity.BarrierGateBE;
import ru.realdocs.blockentity.ReaderBE;
import ru.realdocs.data.DocStore;
import ru.realdocs.data.NbtCodec;
import ru.realdocs.data.OfficeData;
import ru.realdocs.item.DocumentItem;
import ru.realdocs.item.PassportItem;
import ru.realdocs.model.DocModel;
import ru.realdocs.model.PassportModel;
import ru.realdocs.model.PassportTemplate;

/**
 * Server-side logic for the Barrier Gate:
 * auto-scanning approaching vehicles/mounts, manual document presentation,
 * contraband checks (rider + vehicle trunk/saddlebags), alarm triggers, and config GUI sync.
 */
public final class BarrierService {
   private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd.MM HH:mm");

   private BarrierService() {
   }

   public static void tick(ServerLevel level, BlockPos pos, BlockState state, BarrierGateBE be) {
      long now = level.getGameTime();
      boolean open = state.getValue(BarrierGateBlock.OPEN);

      // Keep barrier open while redstone is active OR a vehicle/player is still passing right across the lane
      if (open && !be.redstonePowered && now >= be.openUntil) {
         if (!hasEntityInLane(level, pos, state, be.armLength)) {
            BarrierGateBlock.setOpen(level, pos, state, false, 0);
            return;
         }
         be.openUntil = now + 20L;
      }

      // Reset red deny lamp after 3s
      if (!open && state.getValue(BarrierGateBlock.SIGNAL) != 0 && now >= be.signalUntil) {
         BarrierGateBlock.setOpen(level, pos, state, false, 0);
      }

      // Auto-scan approaching mounted players (modded cars, horses, boats, minecarts)
      if (!open && be.autoScan) {
         if (be.scanCooldown > 0) {
            be.scanCooldown--;
         } else {
            be.scanCooldown = 10;
            AABB zone = scanBox(pos, state, be.armLength);
            List<ServerPlayer> players = level.getEntitiesOfClass(ServerPlayer.class, zone, p -> !p.isSpectator() && p.isPassenger());
            for (ServerPlayer sp : players) {
               if (now - be.lastDenyTick < 50L) {
                  break;
               }
               checkPlayer(sp, level, pos, state, be, true);
               break;
            }
         }
      }
   }

   private static AABB laneBox(BlockPos pos, BlockState state, int len) {
      Direction f = state.getValue(BarrierGateBlock.FACING);
      Direction arm = f.getClockWise();
      BlockPos end = pos.relative(arm, len);
      return new AABB(
         Math.min(pos.getX(), end.getX()) - 0.5,
         pos.getY(),
         Math.min(pos.getZ(), end.getZ()) - 0.5,
         Math.max(pos.getX(), end.getX()) + 1.5,
         pos.getY() + 2.5,
         Math.max(pos.getZ(), end.getZ()) + 1.5
      );
   }

   private static AABB scanBox(BlockPos pos, BlockState state, int len) {
      return laneBox(pos, state, len).inflate(2.2, 0.5, 2.2);
   }

   private static boolean hasEntityInLane(ServerLevel level, BlockPos pos, BlockState state, int len) {
      AABB box = laneBox(pos, state, len);
      return !level.getEntitiesOfClass(ServerPlayer.class, box, p -> !p.isSpectator()).isEmpty();
   }

   public static void interact(ServerPlayer sp, BlockPos pos) {
      if (!(sp.level() instanceof ServerLevel sl)) {
         return;
      }
      BlockState state = sl.getBlockState(pos);
      if (!(state.getBlock() instanceof BarrierGateBlock) || !(sl.getBlockEntity(pos) instanceof BarrierGateBE be)) {
         return;
      }
      ItemStack held = sp.getMainHandItem();
      if (held.isEmpty() && sp.isSecondaryUseActive()) {
         if (be.isOwner(sp)) {
            sendConfig(sp, pos, be);
         } else {
            sp.displayClientMessage(L.c(L.k("Настраивать шлагбаум может только владелец: ") + be.ownerName).withStyle(ChatFormatting.RED), true);
         }
         return;
      }

      checkPlayer(sp, sl, pos, state, be, false);
   }

   public static void toggleManual(ServerPlayer sp, CompoundTag t) {
      BlockPos pos = BlockPos.of(t.getLong("Pos"));
      if (!(sp.level() instanceof ServerLevel sl) || !sl.isLoaded(pos)
         || sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 100.0
         || !(sl.getBlockEntity(pos) instanceof BarrierGateBE be)) {
         return;
      }
      if (!be.isOwner(sp)) {
         return;
      }
      BlockState state = sl.getBlockState(pos);
      if (state.getBlock() instanceof BarrierGateBlock) {
         boolean nextOpen = !state.getValue(BarrierGateBlock.OPEN);
         be.openUntil = nextOpen ? sl.getGameTime() + be.openTime * 20L : 0L;
         BarrierGateBlock.setOpen(sl, pos, state, nextOpen, nextOpen ? 1 : 0);
         sp.displayClientMessage(L.c(nextOpen ? L.k("Шлагбаум открыт") : L.k("Шлагбаум закрыт")).withStyle(nextOpen ? ChatFormatting.GREEN : ChatFormatting.YELLOW), true);
      }
   }

   private static void checkPlayer(ServerPlayer sp, ServerLevel sl, BlockPos pos, BlockState state, BarrierGateBE be, boolean auto) {
      VehicleInspect.Info vinfo = VehicleInspect.describe(sp);
      String me = sp.getGameProfile().getName();
      String vtag = vinfo.mounted() ? " [" + vinfo.vehicleName() + "]" : "";

      if (be.vehiclesOnly && !vinfo.mounted()) {
         deny(sp, sl, pos, state, be, me + vtag, L.k("Полоса только для транспорта"), false);
         return;
      }

      // 0. Automatic Wanted DB check
      OfficeData.WantedEntry wanted = OfficeData.get(sp.server).wantedOf(me);
      if (wanted != null) {
         deny(sp, sl, pos, state, be, me + vtag, L.k("В РОЗЫСКЕ: ") + wanted.reason, true);
         return;
      }

      ItemStack doc = VehicleInspect.findDocument(sp, auto || vinfo.mounted());
      if (doc.isEmpty()) {
         if (!auto) {
            sp.displayClientMessage(L.c(L.k("Предъявите паспорт, удостоверение, билет или пропуск")).withStyle(ChatFormatting.YELLOW), true);
         } else {
            deny(sp, sl, pos, state, be, me + vtag, L.k("Нет документа для проезда"), false);
         }
         return;
      }

      // 1. Validate document
      String why;
      boolean forged = false;
      String what;
      String docHolder = "";
      if (doc.getItem() instanceof PassportItem) {
         PassportModel p = NbtCodec.readPass(doc);
         int kind = p.format == PassportTemplate.FORMAT_BOOK ? ReaderBE.K_PASSPORT
            : (p.format == PassportTemplate.FORMAT_CARD ? ReaderBE.K_CARD
            : (p.format == PassportTemplate.FORMAT_TICKET ? ReaderBE.K_TICKET : 0));
         what = p.holderName.isEmpty() ? L.k("паспорт") : p.holderName;
         docHolder = p.holderName;
         CheckRes res = checkPassport(sp, be, doc, p, kind);
         why = res.why;
         forged = res.forged;
      } else {
         DocModel d = NbtCodec.readDoc(doc);
         what = L.k(d.templateName()) + (d.regNo.isEmpty() ? "" : " " + d.regNo);
         docHolder = d.holder;
         CheckRes res = checkDocument(sp, be, doc, d);
         why = res.why;
         forged = res.forged;
      }

      if (why == null && docHolder != null && !docHolder.isBlank()) {
         OfficeData.WantedEntry hw = OfficeData.get(sp.server).wantedOf(docHolder);
         if (hw != null) {
            why = L.k("В РОЗЫСКЕ: ") + hw.reason;
            forged = true;
         }
      }

      // 2. Check contraband in rider inventory + vehicle trunk/saddlebags/passengers
      boolean contrabandHit = false;
      if (why == null && be.checkContraband) {
         String item = VehicleInspect.findContraband(sp, be.contraband);
         if (item != null) {
            why = L.k("Контрабанда: ") + item;
            contrabandHit = true;
         }
      }

      if (why != null) {
         deny(sp, sl, pos, state, be, me + vtag + " · " + what, why, forged || contrabandHit);
         return;
      }

      // 3. Collect toll fee if configured
      boolean paidToll = false;
      if (FeeUtil.active(be.feeItem, be.feeCount)) {
         if (!FeeUtil.charge(sp, be.feeItem, be.feeCount)) {
            deny(sp, sl, pos, state, be, me + vtag + " · " + what, L.k("Пошлина за проезд: ") + FeeUtil.format(be.feeItem, be.feeCount), false);
            return;
         }
         be.vaultCount += be.feeCount;
         paidToll = true;
      }

      // Approved! Open the barrier arm smoothly
      be.passes++;
      be.openUntil = sl.getGameTime() + be.openTime * 20L;
      be.addLog(LocalDateTime.now().format(STAMP) + " ✔ " + me + vtag + " · " + what + (paidToll ? " [$]" : ""));
      BarrierGateBlock.setOpen(sl, pos, state, true, 1);
      sl.playSound(null, pos, (SoundEvent)ModSounds.READER_OK.get(), SoundSource.BLOCKS, 0.85F, 1.0F);
      if (paidToll) {
         sl.playSound(null, pos, (SoundEvent)ModSounds.CASH.get(), SoundSource.BLOCKS, 0.85F, 1.05F);
      }
      String msg = L.k("Проезд разрешён") + (vinfo.mounted() ? " (" + vinfo.vehicleName() + ")" : "")
         + (paidToll ? " · " + FeeUtil.format(be.feeItem, be.feeCount) : "");
      sp.displayClientMessage(L.c(msg).withStyle(ChatFormatting.GREEN), true);
   }

   private static void deny(ServerPlayer sp, ServerLevel sl, BlockPos pos, BlockState state, BarrierGateBE be, String subject, String why, boolean serious) {
      long now = sl.getGameTime();
      be.lastDenyTick = now;
      be.signalUntil = now + 60L;
      be.addLog(LocalDateTime.now().format(STAMP) + " ✘ " + subject + " · " + why);
      BarrierGateBlock.setOpen(sl, pos, state, false, 2);
      sl.playSound(null, pos, (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
      sp.displayClientMessage(L.c(L.k("Проезд запрещён: ") + why).withStyle(ChatFormatting.RED), true);
      if (serious && be.alarmOnDeny) {
         triggerAlarms(sl, pos, 12, 8);
      }
      ServerPlayer ownerOnline = BureauService.online(sp.server, be.ownerUuid);
      AdvService.onDenial(ownerOnline != null ? ownerOnline : sp);
   }

   private static void triggerAlarms(ServerLevel sl, BlockPos center, int radius, int seconds) {
      int sec = Math.max(2, Math.min(30, seconds));
      BlockPos.betweenClosedStream(center.offset(-radius, -4, -radius), center.offset(radius, 4, radius)).forEach(p -> {
         BlockState st = sl.getBlockState(p);
         if (st.getBlock() instanceof AlarmBlock) {
            AlarmBlock.trigger(sl, p.immutable(), sec);
         }
      });
   }

   /** Called by GuardService when a Border Guard approves a traveler near a barrier gate. */
   public static void openNearby(ServerLevel sl, BlockPos center, int radius, int seconds) {
      BlockPos.betweenClosedStream(center.offset(-radius, -3, -radius), center.offset(radius, 3, radius)).forEach(p -> {
         BlockState st = sl.getBlockState(p);
         if (st.getBlock() instanceof BarrierGateBlock && sl.getBlockEntity(p) instanceof BarrierGateBE be) {
            be.openUntil = sl.getGameTime() + Math.max(2, seconds) * 20L;
            BarrierGateBlock.setOpen(sl, p.immutable(), st, true, 1);
         }
      });
   }

   private record CheckRes(String why, boolean forged) {
   }

   private static CheckRes checkPassport(ServerPlayer sp, BarrierGateBE be, ItemStack stack, PassportModel p, int kind) {
      if (kind == 0 || (be.kinds & kind) == 0) {
         return new CheckRes(L.k("Этот тип документа не принимается"), false);
      }
      DocService.VerifyResult vr = PassportService.verify(sp.server, stack);
      if (vr.status() != DocService.Status.OK) {
         boolean isForge = p.forged || vr.status() == DocService.Status.FORGED;
         return new CheckRes(L.k("Документ недействителен") + (vr.lines().isEmpty() ? "" : ": " + vr.lines().get(0)), isForge);
      }
      LocalDate exp = DocModel.parseDate(p.values.getOrDefault("expiry", ""));
      if (exp != null && LocalDate.now().isAfter(exp)) {
         return new CheckRes(L.k("Срок действия истёк"), false);
      }
      if (be.holderOnly && kind != ReaderBE.K_TICKET && !p.holderUuid.isEmpty() && !p.holderUuid.equals(sp.getUUID().toString())) {
         return new CheckRes(L.k("Чужой документ"), false);
      }
      if (!be.filter.isBlank()) {
         String f = be.filter.toLowerCase(Locale.ROOT);
         PassportTemplate t = DocStore.get(sp.server).templates.get(p.templateId);
         String hay = ((t == null ? "" : t.name + " " + t.org + " " + t.title + " " + t.id) + " " + p.holderName).toLowerCase(Locale.ROOT);
         if (!hay.contains(f)) {
            return new CheckRes(L.k("Не подходит для этого КПП"), false);
         }
      }
      return new CheckRes(null, false);
   }

   private static CheckRes checkDocument(ServerPlayer sp, BarrierGateBE be, ItemStack stack, DocModel d) {
      if ((be.kinds & ReaderBE.K_DOCUMENT) == 0) {
         return new CheckRes(L.k("Обычные документы здесь не принимаются"), false);
      }
      if (!d.issued) {
         return new CheckRes(L.k("Документ не выпущен"), false);
      }
      if (d.copy) {
         return new CheckRes(L.k("Копия не подходит — нужен оригинал"), false);
      }
      DocService.VerifyResult vr = DocService.verify(sp.server, stack);
      if (vr.status() != DocService.Status.OK) {
         boolean isForge = d.forged || vr.status() == DocService.Status.FORGED;
         return new CheckRes(L.k("Документ недействителен") + (vr.lines().isEmpty() ? "" : ": " + vr.lines().get(0)), isForge);
      }
      if (!d.expires.isBlank()) {
         LocalDate exp = DocModel.parseDate(d.expires);
         if (exp != null && LocalDate.now().isAfter(exp)) {
            return new CheckRes(L.k("Срок действия истёк"), false);
         }
      }
      if (be.holderOnly && !d.holder.isEmpty() && !d.holder.equalsIgnoreCase(sp.getGameProfile().getName())) {
         return new CheckRes(L.k("Документ выписан на другого игрока"), false);
      }
      if (!be.filter.isBlank()) {
         String f = be.filter.toLowerCase(Locale.ROOT);
         String hay = (d.org + " " + d.templateName() + " " + d.regNo + " " + d.holder + " " + d.subject + " " + d.number).toLowerCase(Locale.ROOT);
         if (!hay.contains(f)) {
            return new CheckRes(L.k("Не подходит для этого КПП"), false);
         }
      }
      return new CheckRes(null, false);
   }

   public static void sendConfig(ServerPlayer sp, BlockPos pos, BarrierGateBE be) {
      CompoundTag t = new CompoundTag();
      t.putLong("Pos", pos.asLong());
      t.putInt("ArmLen", be.armLength);
      t.putInt("OpenTime", be.openTime);
      t.putInt("Kinds", be.kinds);
      t.putString("Filter", be.filter);
      t.putBoolean("HolderOnly", be.holderOnly);
      t.putBoolean("AutoScan", be.autoScan);
      t.putBoolean("VehiclesOnly", be.vehiclesOnly);
      t.putBoolean("CheckContraband", be.checkContraband);
      t.putString("Contraband", be.contraband);
      t.putBoolean("AlarmOnDeny", be.alarmOnDeny);
      t.putString("Label", be.label);
      t.putString("FeeItem", be.feeItem);
      t.putInt("FeeCnt", be.feeCount);
      t.putInt("Vault", be.vaultCount);
      t.putString("VaultText", FeeUtil.format(be.feeItem, be.vaultCount));
      t.putInt("Passes", be.passes);
      ListTag log = new ListTag();
      for (String s : be.log) {
         log.add(StringTag.valueOf(s));
      }
      t.put("Log", log);
      BureauService.send(sp, "barrier_cfg", t);
   }

   public static void saveConfig(ServerPlayer sp, CompoundTag t) {
      BlockPos pos = BlockPos.of(t.getLong("Pos"));
      if (!(sp.level() instanceof ServerLevel sl) || !sl.isLoaded(pos)
         || sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 100.0
         || !(sl.getBlockEntity(pos) instanceof BarrierGateBE be)) {
         return;
      }
      if (!be.isOwner(sp)) {
         return;
      }
      be.armLength = Math.max(2, Math.min(5, t.getInt("ArmLen")));
      be.openTime = Math.max(2, Math.min(30, t.getInt("OpenTime")));
      be.kinds = t.getInt("Kinds") & 15;
      if (be.kinds == 0) {
         be.kinds = 15;
      }
      be.filter = DocService.clean(t.getString("Filter"), 48, false);
      be.holderOnly = t.getBoolean("HolderOnly");
      be.autoScan = t.getBoolean("AutoScan");
      be.vehiclesOnly = t.getBoolean("VehiclesOnly");
      be.checkContraband = t.getBoolean("CheckContraband");
      be.contraband = DocService.clean(t.getString("Contraband"), 240, false);
      be.alarmOnDeny = t.getBoolean("AlarmOnDeny");
      be.label = DocService.clean(t.getString("Label"), 40, false);
      String fi = FeeUtil.cleanItem(t.getString("FeeItem"));
      be.feeItem = fi.isEmpty() ? FeeUtil.DEFAULT_ITEM : fi;
      be.feeCount = Math.max(0, Math.min(64, t.getInt("FeeCnt")));
      be.sync();

      BlockState state = sl.getBlockState(pos);
      if (state.getBlock() instanceof BarrierGateBlock) {
         BarrierGateBlock.syncArmBlocks(sl, pos, state, be.armLength, state.getValue(BarrierGateBlock.OPEN));
      }
      sp.displayClientMessage(L.c(L.k("Настройки шлагбаума сохранены")).withStyle(ChatFormatting.GREEN), true);
   }

   public static void collectVault(ServerPlayer sp, CompoundTag t) {
      BlockPos pos = BlockPos.of(t.getLong("Pos"));
      if (!(sp.level() instanceof ServerLevel sl) || !sl.isLoaded(pos)
         || sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 100.0
         || !(sl.getBlockEntity(pos) instanceof BarrierGateBE be) || !be.isOwner(sp)) {
         return;
      }
      if (be.vaultCount <= 0) {
         DocService.err(sp, L.k("Касса шлагбаума пуста."));
         return;
      }
      int amt = be.vaultCount;
      be.vaultCount = 0;
      be.sync();
      FeeUtil.giveCurrency(sp, be.feeItem, amt);
      sl.playSound(null, pos, (SoundEvent)ModSounds.CASH.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
      DocService.ok(sp, L.k("Получена выручка пошлин: ") + FeeUtil.format(be.feeItem, amt));
      sendConfig(sp, pos, be);
   }
}
