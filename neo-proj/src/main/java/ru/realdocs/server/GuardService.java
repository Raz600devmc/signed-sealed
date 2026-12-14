package ru.realdocs.server;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.L;
import ru.realdocs.ModItems;
import ru.realdocs.ModSounds;
import ru.realdocs.block.AlarmBlock;
import ru.realdocs.block.ShutterWindowBlock;
import ru.realdocs.block.TicketGateBlock;
import ru.realdocs.blockentity.ReaderBE;
import ru.realdocs.data.DocStore;
import ru.realdocs.data.NbtCodec;
import ru.realdocs.data.OfficeData;
import ru.realdocs.data.Tags;
import ru.realdocs.entity.BorderGuardEntity;
import ru.realdocs.item.DocumentItem;
import ru.realdocs.item.PassportItem;
import ru.realdocs.model.DocModel;
import ru.realdocs.model.PassportModel;
import ru.realdocs.model.PassportTemplate;
import ru.realdocs.model.StampModel;

/** Server-side logic for the customizable Border Guard NPC: inspection, dialogue, reactions and GUI sync. */
public final class GuardService {
   private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd.MM HH:mm");
   private static final DateTimeFormatter PUNCH = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

   private GuardService() {
   }

   public static void interact(ServerPlayer sp, BorderGuardEntity g) {
      ItemStack held = sp.getMainHandItem();
      if (held.isEmpty() && sp.isSecondaryUseActive()) {
         if (g.canConfigure(sp)) {
            sendConfig(sp, g);
         } else {
            say(sp, g, L.k("Настраивать пограничника может только владелец: ") + g.ownerName, ChatFormatting.RED);
         }
         return;
      }

      if (held.isEmpty()) {
         if (sp.isPassenger()) {
            ItemStack found = VehicleInspect.findDocument(sp, true);
            if (!found.isEmpty()) {
               inspect(sp, g, found);
               return;
            }
         }
         say(sp, g, g.msgGreet.isBlank() ? L.k(BorderGuardEntity.DEFAULT_GREET) : BorderGuardEntity.localizeDefault(g.msgGreet), ChatFormatting.YELLOW);
         g.level().playSound(null, g.blockPosition(), SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 0.7F, 0.95F);
         return;
      }

      inspect(sp, g, held);
   }

   private static void say(ServerPlayer sp, BorderGuardEntity g, String text, ChatFormatting col) {
      sp.sendSystemMessage(
         L.c("[" + BorderGuardEntity.localizeDefault(g.guardName) + "] ").withStyle(ChatFormatting.GOLD).append(L.c(text).withStyle(col))
      );
      sp.displayClientMessage(L.c(text).withStyle(col), true);
   }

   private static void inspect(ServerPlayer sp, BorderGuardEntity g, ItemStack held) {
      String rawMe = sp.getGameProfile().getName();
      String me = rawMe;
      VehicleInspect.Info vinfo = VehicleInspect.describe(sp);
      if (vinfo.mounted()) {
         me = me + " [" + vinfo.vehicleName() + "]";
      }
      boolean forged = false;
      String why;
      String what;
      String docHolder = "";

      if (held.getItem() instanceof PassportItem) {
         PassportModel p = NbtCodec.readPass(held);
         int kind = p.format == PassportTemplate.FORMAT_BOOK ? ReaderBE.K_PASSPORT
            : (p.format == PassportTemplate.FORMAT_CARD ? ReaderBE.K_CARD
            : (p.format == PassportTemplate.FORMAT_TICKET ? ReaderBE.K_TICKET : 0));
         what = p.holderName.isEmpty() ? L.k("паспорт") : p.holderName;
         docHolder = p.holderName;
         CheckRes res = checkPassport(sp, g, held, p, kind);
         why = res.why;
         forged = res.forged;
      } else if (held.getItem() instanceof DocumentItem) {
         DocModel d = NbtCodec.readDoc(held);
         what = L.k(d.templateName()) + (d.regNo.isEmpty() ? "" : " " + d.regNo);
         docHolder = d.holder;
         CheckRes res = checkDocument(sp, g, held, d);
         why = res.why;
         forged = res.forged;
      } else {
         say(sp, g, g.msgGreet.isBlank() ? L.k("Предъявите паспорт, удостоверение, билет или пропуск.") : BorderGuardEntity.localizeDefault(g.msgGreet), ChatFormatting.YELLOW);
         return;
      }

      // Check Wanted DB on player & document holder!
      OfficeData.WantedEntry wanted = OfficeData.get(sp.server).wantedOf(rawMe);
      if (wanted == null && docHolder != null && !docHolder.isBlank()) {
         wanted = OfficeData.get(sp.server).wantedOf(docHolder);
      }
      if (wanted != null) {
         why = L.k("В РОЗЫСКЕ: ") + wanted.reason;
         forged = true;
      }

      g.swing(InteractionHand.MAIN_HAND);

      if (why != null) {
         String phrase = forged
            ? (g.msgForge.isBlank() ? L.k(BorderGuardEntity.DEFAULT_FORGE) : BorderGuardEntity.localizeDefault(g.msgForge))
            : (g.msgDeny.isBlank() ? L.k(BorderGuardEntity.DEFAULT_DENY) : BorderGuardEntity.localizeDefault(g.msgDeny));
         say(sp, g, phrase + " (" + why + ")", ChatFormatting.RED);
         g.level().playSound(null, g.blockPosition(), (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.NEUTRAL, 0.9F, 1.0F);
         g.addLog(LocalDateTime.now().format(STAMP) + " ✘ " + me + " · " + what + " · " + why);
         ServerPlayer ownerOnline = BureauService.online(sp.server, g.ownerUuid);
         AdvService.onDenial(ownerOnline != null ? ownerOnline : sp);
         if (g.level() instanceof ServerLevel sl) {
            boolean doAlarm = (forged && g.alarmOnForge) || g.denyAction >= 1;
            boolean doShutter = g.denyAction >= 2;
            if (doAlarm) {
               triggerNearbyAlarms(sl, g.blockPosition(), 10, g.pulse);
            }
            if (doShutter) {
               setNearbyShutters(sl, g.blockPosition(), 5, false);
            }
         }
         return;
      }

      // Visa / border duty fee
      boolean paidFee = false;
      if (FeeUtil.active(g.feeItem, g.feeCount)) {
         if (!FeeUtil.charge(sp, g.feeItem, g.feeCount)) {
            String feeMsg = L.k("Визовый сбор / пошлина: ") + FeeUtil.format(g.feeItem, g.feeCount);
            say(sp, g, feeMsg, ChatFormatting.RED);
            g.level().playSound(null, g.blockPosition(), (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.NEUTRAL, 0.85F, 1.0F);
            g.addLog(LocalDateTime.now().format(STAMP) + " ✘ " + me + " · " + feeMsg);
            return;
         }
         g.vaultCount += g.feeCount;
         paidFee = true;
      }

      // Apply punch / take mode
      if (g.mode == ReaderBE.MODE_PUNCH) {
         CompoundTag punch = Tags.element(held, GateService.PUNCH_TAG);
         if (punch != null) {
            String msg = L.k("Документ уже использован: ") + punch.getString("Gate") + ", " + punch.getString("Date");
            say(sp, g, (g.msgDeny.isBlank() ? L.k(BorderGuardEntity.DEFAULT_DENY) : BorderGuardEntity.localizeDefault(g.msgDeny)) + " (" + msg + ")", ChatFormatting.RED);
            g.addLog(LocalDateTime.now().format(STAMP) + " ✘ " + me + " · " + what + " · " + L.k("уже использован"));
            return;
         }
         String now = LocalDateTime.now().format(PUNCH);
         Tags.update(held, tag -> {
            CompoundTag c = new CompoundTag();
            c.putString("Gate", g.guardName);
            c.putString("Date", now);
            tag.put(GateService.PUNCH_TAG, c);
         });
      } else if (g.mode == ReaderBE.MODE_TAKE && !sp.getAbilities().instabuild) {
         held.shrink(1);
      }

      g.passes++;
      g.addLog(LocalDateTime.now().format(STAMP) + " ✔ " + me + " · " + what + (paidFee ? " [$]" : ""));
      String allowTxt = g.msgAllow.isBlank() ? L.k(BorderGuardEntity.DEFAULT_ALLOW) : BorderGuardEntity.localizeDefault(g.msgAllow);
      if (paidFee) {
         allowTxt += " (" + FeeUtil.format(g.feeItem, g.feeCount) + ")";
      }
      say(sp, g, allowTxt, ChatFormatting.GREEN);
      g.level().playSound(null, g.blockPosition(), (SoundEvent)ModSounds.STAMP.get(), SoundSource.NEUTRAL, 0.85F, 1.05F);
      if (paidFee) {
         g.level().playSound(null, g.blockPosition(), (SoundEvent)ModSounds.CASH.get(), SoundSource.NEUTRAL, 0.85F, 1.0F);
      }

      if (g.level() instanceof ServerLevel sl) {
         if (g.allowAction >= 1) {
            openNearbyPassages(sl, g.blockPosition(), 6, g.pulse);
            BarrierService.openNearby(sl, g.blockPosition(), 10, Math.max(4, g.pulse));
         }
         if (g.allowAction >= 2) {
            setNearbyShutters(sl, g.blockPosition(), 5, true);
         }
      }
   }

   private record CheckRes(String why, boolean forged) {}

   private static boolean matchesText(String filter, String hay) {
      if (filter == null || filter.isBlank()) {
         return true;
      }
      String h = hay.toLowerCase(Locale.ROOT);
      for (String f : filter.toLowerCase(Locale.ROOT).split(",")) {
         if (!f.isBlank() && h.contains(f.strip())) {
            return true;
         }
      }
      return false;
   }

   private static boolean hasRequiredStamp(ServerPlayer sp, String req, List<DocModel.StampRef> stamps) {
      if (req == null || req.isBlank()) {
         return true;
      }
      DocStore store = DocStore.get(sp.server);
      String q = req.toLowerCase(Locale.ROOT);
      for (DocModel.StampRef ref : stamps) {
         if (ref.forged) {
            continue;
         }
         StampModel sm = store.stamps.get(ref.id);
         String hay = ref.id + (sm == null ? "" : " " + sm.org + " " + sm.top + " " + sm.bottom);
         if (matchesText(q, hay)) {
            return true;
         }
      }
      return false;
   }

   private static CheckRes checkPassport(ServerPlayer sp, BorderGuardEntity g, ItemStack held, PassportModel p, int kind) {
      if (kind == 0 || (g.kinds & kind) == 0) {
         return new CheckRes(L.k("Этот вид документа здесь не принимается."), false);
      }
      if (g.checkAuth) {
         DocService.VerifyResult vr = PassportService.verify(sp.server, held);
         if (vr.status() != DocService.Status.OK) {
            boolean isForge = p.forged || vr.status() == DocService.Status.FORGED;
            return new CheckRes(L.k("Документ недействителен") + (vr.lines().isEmpty() ? "." : ": " + vr.lines().get(0)), isForge);
         }
      }
      if (g.checkExpiry) {
         LocalDate exp = DocModel.parseDate(p.values.getOrDefault("expiry", ""));
         if (exp != null && LocalDate.now().isAfter(exp)) {
            return new CheckRes(L.k("Срок действия истёк ") + DocModel.formatDate(exp) + ".", false);
         }
      }
      if (g.holderOnly && kind != ReaderBE.K_TICKET && !p.holderUuid.isEmpty() && !p.holderUuid.equals(sp.getUUID().toString())) {
         return new CheckRes(L.k("Документ выдан другому человеку."), false);
      }
      if (!g.zone.isBlank() && kind != ReaderBE.K_TICKET) {
         return new CheckRes(L.k("Нужен пропуск в зону «") + g.zone + "».", false);
      }
      if (!hasRequiredStamp(sp, g.reqStamp, p.stamps)) {
         return new CheckRes(L.k("Отсутствует требуемая печать/виза: ") + g.reqStamp, false);
      }
      PassportTemplate t = DocStore.get(sp.server).templates.get(p.templateId);
      String hay = (t == null ? "" : t.name + " " + t.org + " " + t.title + " " + t.id) + " " + p.holderName;
      if (!matchesText(g.filter, hay)) {
         return new CheckRes(L.k("Документ не соответствует требованиям поста."), false);
      }
      return new CheckRes(null, false);
   }

   private static CheckRes checkDocument(ServerPlayer sp, BorderGuardEntity g, ItemStack held, DocModel d) {
      if ((g.kinds & ReaderBE.K_DOCUMENT) == 0) {
         return new CheckRes(L.k("Этот вид документа здесь не принимается."), false);
      }
      if (!d.issued) {
         return new CheckRes(L.k("Черновик — документ не выпущен."), false);
      }
      if (d.copy) {
         return new CheckRes(L.k("Копия не подходит — нужен оригинал."), false);
      }
      if (g.checkAuth) {
         DocService.VerifyResult vr = DocService.verify(sp.server, held);
         if (vr.status() != DocService.Status.OK) {
            boolean isForge = d.forged || vr.status() == DocService.Status.FORGED;
            return new CheckRes(L.k("Документ недействителен") + (vr.lines().isEmpty() ? "." : ": " + vr.lines().get(0)), isForge);
         }
      }
      if (g.checkExpiry && !d.expires.isBlank()) {
         LocalDate exp = DocModel.parseDate(d.expires);
         if (exp != null && LocalDate.now().isAfter(exp)) {
            return new CheckRes(L.k("Срок действия истёк ") + DocModel.formatDate(exp) + ".", false);
         }
      }
      if (g.holderOnly && !d.holder.isEmpty() && !d.holder.equalsIgnoreCase(sp.getGameProfile().getName())) {
         return new CheckRes(L.k("Документ выдан другому человеку."), false);
      }
      if (!g.zone.isBlank()) {
         boolean ok = false;
         for (String z : d.zoneList()) {
            if (z.equalsIgnoreCase(g.zone.trim())) {
               ok = true;
            }
         }
         if (!ok) {
            return new CheckRes(L.k("Нет допуска в зону «") + g.zone + "».", false);
         }
      }
      if (!hasRequiredStamp(sp, g.reqStamp, d.stamps)) {
         return new CheckRes(L.k("Отсутствует требуемая печать: ") + g.reqStamp, false);
      }
      String hay = d.org + " " + d.templateName() + " " + d.regNo + " " + d.holder + " " + d.subject + " " + d.number;
      if (!matchesText(g.filter, hay)) {
         return new CheckRes(L.k("Документ не соответствует требованиям поста."), false);
      }
      return new CheckRes(null, false);
   }

   private static void triggerNearbyAlarms(ServerLevel sl, BlockPos center, int r, int seconds) {
      for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -4, -r), center.offset(r, 4, r))) {
         if (sl.getBlockState(p).getBlock() instanceof AlarmBlock) {
            AlarmBlock.trigger(sl, p.immutable(), seconds);
         }
      }
   }

   private static void setNearbyShutters(ServerLevel sl, BlockPos center, int r, boolean open) {
      for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 3, r))) {
         BlockState st = sl.getBlockState(p);
         if (st.getBlock() instanceof ShutterWindowBlock) {
            ShutterWindowBlock.setOpen(sl, p.immutable(), st, open);
         }
      }
   }

   private static void openNearbyPassages(ServerLevel sl, BlockPos center, int r, int seconds) {
      for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 2, r))) {
         BlockState st = sl.getBlockState(p);
         if (st.getBlock() instanceof TicketGateBlock) {
            TicketGateBlock.pulse(sl, p.immutable(), st, seconds);
         } else if (st.getBlock() instanceof DoorBlock db && !st.getValue(DoorBlock.OPEN)) {
            db.setOpen(null, sl, st, p.immutable(), true);
         } else if (st.getBlock() instanceof FenceGateBlock && !st.getValue(FenceGateBlock.OPEN)) {
            sl.setBlock(p.immutable(), st.setValue(FenceGateBlock.OPEN, true), 10);
         }
      }
   }

   public static void sendConfig(ServerPlayer sp, BorderGuardEntity g) {
      CompoundTag t = new CompoundTag();
      t.putInt("EntityId", g.getId());
      t.putString("Owner", g.ownerName);
      t.putString("Members", g.membersText());
      t.putString("GuardName", g.guardName);
      t.putInt("Skin", g.getSkin());
      t.putBoolean("Stationary", g.isStationary());
      t.putBoolean("Invuln", g.isGuardInvulnerable());
      t.putInt("Kinds", g.kinds);
      t.putString("Filter", g.filter);
      t.putString("Zone", g.zone);
      t.putString("ReqStamp", g.reqStamp);
      t.putBoolean("CheckAuth", g.checkAuth);
      t.putBoolean("CheckExpiry", g.checkExpiry);
      t.putBoolean("Holder", g.holderOnly);
      t.putInt("Mode", g.mode);
      t.putString("MsgGreet", g.msgGreet);
      t.putString("MsgAllow", g.msgAllow);
      t.putString("MsgDeny", g.msgDeny);
      t.putString("MsgForge", g.msgForge);
      t.putInt("AllowAction", g.allowAction);
      t.putInt("DenyAction", g.denyAction);
      t.putBoolean("AlarmOnForge", g.alarmOnForge);
      t.putInt("Pulse", g.pulse);
      t.putString("FeeItem", g.feeItem);
      t.putInt("FeeCnt", g.feeCount);
      t.putInt("Vault", g.vaultCount);
      t.putString("VaultText", FeeUtil.format(g.feeItem, g.vaultCount));
      t.putInt("Passes", g.passes);
      ListTag l = new ListTag();
      for (int i = g.log.size() - 1; i >= 0; i--) {
         l.add(StringTag.valueOf(g.log.get(i)));
      }
      t.put("Log", l);
      BureauService.send(sp, "guard_cfg", t);
   }

   public static void handle(ServerPlayer sp, String action, CompoundTag t) {
      Entity e = sp.level().getEntity(t.getInt("EntityId"));
      if (!(e instanceof BorderGuardEntity g) || g.distanceToSqr(sp) > 100.0 || !g.canConfigure(sp)) {
         return;
      }
      if ("guard_remove".equals(action)) {
         if (g.vaultCount > 0) {
            FeeUtil.giveCurrency(sp, g.feeItem, g.vaultCount);
            g.vaultCount = 0;
         }
         g.discard();
         PaperService.give(sp, new ItemStack(ModItems.BORDER_GUARD.get()));
         DocService.ok(sp, L.k("Пограничник снят с поста."));
         return;
      }
      if ("guard_collect".equals(action)) {
         if (g.vaultCount <= 0) {
            DocService.err(sp, L.k("Касса пограничника пуста."));
            return;
         }
         int amt = g.vaultCount;
         g.vaultCount = 0;
         FeeUtil.giveCurrency(sp, g.feeItem, amt);
         g.level().playSound(null, g.blockPosition(), (SoundEvent)ModSounds.CASH.get(), SoundSource.NEUTRAL, 0.9F, 1.0F);
         DocService.ok(sp, L.k("Получена выручка визовых сборов: ") + FeeUtil.format(g.feeItem, amt));
         sendConfig(sp, g);
         return;
      }
      if ("guard_save".equals(action)) {
         g.applyGuardName(DocService.clean(t.getString("GuardName"), 36, false));
         g.setSkin(t.getInt("Skin"));
         g.setStationary(t.getBoolean("Stationary"));
         g.setGuardInvulnerable(t.getBoolean("Invuln"));
         g.setMembers(t.getString("Members"));
         g.kinds = t.getInt("Kinds") & 15;
         g.filter = DocService.clean(t.getString("Filter"), 120, false);
         g.zone = DocService.clean(t.getString("Zone"), 32, false);
         g.reqStamp = DocService.clean(t.getString("ReqStamp"), 64, false);
         g.checkAuth = t.getBoolean("CheckAuth");
         g.checkExpiry = t.getBoolean("CheckExpiry");
         g.holderOnly = t.getBoolean("Holder");
         g.mode = Math.max(0, Math.min(2, t.getInt("Mode")));
         g.msgGreet = DocService.clean(t.getString("MsgGreet"), 100, false);
         g.msgAllow = DocService.clean(t.getString("MsgAllow"), 100, false);
         g.msgDeny = DocService.clean(t.getString("MsgDeny"), 100, false);
         g.msgForge = DocService.clean(t.getString("MsgForge"), 100, false);
         g.allowAction = Math.max(0, Math.min(2, t.getInt("AllowAction")));
         g.denyAction = Math.max(0, Math.min(2, t.getInt("DenyAction")));
         g.alarmOnForge = t.getBoolean("AlarmOnForge");
         g.pulse = Math.max(1, Math.min(30, t.getInt("Pulse")));
         String fi = FeeUtil.cleanItem(t.getString("FeeItem"));
         g.feeItem = fi.isEmpty() ? FeeUtil.DEFAULT_ITEM : fi;
         g.feeCount = Math.max(0, Math.min(64, t.getInt("FeeCnt")));
         if (t.getBoolean("ClearLog")) {
            g.log.clear();
         }
         DocService.ok(sp, L.k("Настройки пограничника сохранены."));
      }
   }
}
