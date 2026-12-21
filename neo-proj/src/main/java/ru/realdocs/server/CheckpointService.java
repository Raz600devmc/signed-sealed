package ru.realdocs.server;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.L;
import ru.realdocs.ModSounds;
import ru.realdocs.block.AlarmBlock;
import ru.realdocs.block.ShutterWindowBlock;
import ru.realdocs.blockentity.AlarmBE;
import ru.realdocs.blockentity.ArchiveBE;
import ru.realdocs.blockentity.DeskBE;
import ru.realdocs.blockentity.ShutterBE;
import ru.realdocs.item.DocumentItem;
import ru.realdocs.item.PassportItem;

/** Server-side logic for the checkpoint blocks: Shutter Window, Alarm Beacon, and Inspector's Desk. */
public final class CheckpointService {
   private CheckpointService() {
   }

   // --------------------------------------------------------------------------
   // 1. BORDER SHUTTER WINDOW (Papers, Please style)
   // --------------------------------------------------------------------------
   public static void useShutter(ServerPlayer sp, BlockPos pos) {
      useShutter(sp, pos, null);
   }

   public static void useShutter(ServerPlayer sp, BlockPos pos, net.minecraft.world.phys.BlockHitResult hit) {
      if (!(sp.level().getBlockEntity(pos) instanceof ShutterBE be)) {
         return;
      }
      BlockState state = sp.level().getBlockState(pos);
      if (!(state.getBlock() instanceof ShutterWindowBlock)) {
         return;
      }
      boolean open = state.getValue(ShutterWindowBlock.OPEN);
      ItemStack held = sp.getMainHandItem();

      // Clicking the right-hand intercom pillar (speaker grille / red call button)
      if (ShutterWindowBlock.isIntercomHit(state, pos, hit)) {
         if (sp.isSecondaryUseActive()) {
            if (!ru.realdocs.compat.IntercomState.isPluginLoaded()) {
               sp.displayClientMessage(
                  L.c(L.k("Simple Voice Chat не обнаружен — установите мод Simple Voice Chat для голосовой связи.")).withStyle(ChatFormatting.RED),
                  true
               );
               return;
            }
            boolean testOn = ru.realdocs.compat.IntercomState.toggleLoopback(sp.getUUID());
            if (testOn && !be.intercom && be.canUse(sp)) {
               be.intercom = true;
               be.sync();
            }
            sp.level().playSound(
               null, pos,
               (SoundEvent)(testOn ? ModSounds.INTERCOM_ON.get() : ModSounds.INTERCOM_OFF.get()),
               SoundSource.BLOCKS, 0.85F, testOn ? 1.15F : 0.9F
            );
            sp.displayClientMessage(
               L.c(testOn
                  ? L.k("Эхо-тест интеркома ВКЛ — говорите в Simple Voice Chat, чтобы услышать себя через динамик КПП!")
                  : L.k("Эхо-тест интеркома ВЫКЛ.")
               ).withStyle(testOn ? ChatFormatting.AQUA : ChatFormatting.YELLOW),
               true
            );
            return;
         }
         if (be.canUse(sp)) {
            be.intercom = !be.intercom;
            be.sync();
            sp.level().playSound(
               null, pos,
               (SoundEvent)(be.intercom ? ModSounds.INTERCOM_ON.get() : ModSounds.INTERCOM_OFF.get()),
               SoundSource.BLOCKS, 0.85F, 1.0F
            );
            sp.displayClientMessage(
               L.c(be.intercom ? L.k("Интерком ВКЛ — голос передаётся через динамик КПП.") : L.k("Интерком ВЫКЛ.")).withStyle(be.intercom ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
               true
            );
         } else {
            long now = sp.level().getGameTime();
            if (now - be.lastBellTick >= 30L) {
               be.lastBellTick = now;
               sp.level().playSound(null, pos, (SoundEvent)ModSounds.INTERCOM_BELL.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
               sp.displayClientMessage(L.c(L.k("Вызов интеркома отправлен инспектору.")).withStyle(ChatFormatting.AQUA), true);
               if (sp.level() instanceof ServerLevel sl) {
                  for (ServerPlayer p : sl.players()) {
                     if (p != sp && p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0) {
                        p.displayClientMessage(
                           L.c("🔔 " + L.k("[Интерком КПП] ") + sp.getGameProfile().getName() + L.k(" вызывает к окну!")).withStyle(ChatFormatting.GOLD),
                           true
                        );
                     }
                  }
               }
            }
         }
         return;
      }

      // Sneak + right-click (empty hand): toggle shutter open/closed (owner/allowed)
      if (sp.isSecondaryUseActive() && held.isEmpty()) {
         if (!be.canUse(sp)) {
            sp.displayClientMessage(L.c(L.k("Заперто. Владелец: ") + be.ownerName).withStyle(ChatFormatting.RED), true);
            return;
         }
         ShutterWindowBlock.setOpen(sp.level(), pos, state, !open);
         sp.displayClientMessage(L.c(open ? L.k("Ставня закрыта.") : L.k("Ставня открыта.")).withStyle(ChatFormatting.YELLOW), true);
         return;
      }

      if (!open) {
         // Closed shutter: owner/members can open with empty hand, visitors see hint about intercom button
         if (held.isEmpty() && be.canUse(sp)) {
            ShutterWindowBlock.setOpen(sp.level(), pos, state, true);
            sp.displayClientMessage(L.c(L.k("Ставня открыта.")).withStyle(ChatFormatting.GREEN), true);
         } else {
            sp.displayClientMessage(L.c(L.k("Окно закрыто. Нажмите красную кнопку интеркома справа для вызова.")).withStyle(ChatFormatting.RED), true);
         }
         return;
      }

      // Open shutter: pass-through tray interaction!
      if (!held.isEmpty() && ArchiveBE.fits(held)) {
         if (!be.tray.isEmpty()) {
            // Swap item in tray with held item
            ItemStack prev = be.tray;
            be.tray = held.split(1);
            PaperService.give(sp, prev);
         } else {
            be.tray = held.split(1);
         }
         sp.level().playSound(null, pos, (SoundEvent)ModSounds.PAPER.get(), SoundSource.BLOCKS, 0.7F, 1.05F);
         be.sync();
         sp.displayClientMessage(L.c(L.k("Передано в лоток окна.")).withStyle(ChatFormatting.GREEN), true);
         return;
      }

      if (held.isEmpty() && !be.tray.isEmpty()) {
         ItemStack out = be.tray;
         be.tray = ItemStack.EMPTY;
         PaperService.give(sp, out);
         sp.level().playSound(null, pos, (SoundEvent)ModSounds.PAPER.get(), SoundSource.BLOCKS, 0.7F, 0.95F);
         be.sync();
         return;
      }

      if (held.isEmpty() && be.canUse(sp)) {
         ShutterWindowBlock.setOpen(sp.level(), pos, state, false);
         sp.displayClientMessage(L.c(L.k("Ставня закрыта.")).withStyle(ChatFormatting.YELLOW), true);
      } else {
         sp.displayClientMessage(L.c(L.k("Положите документ в лоток окна или нажмите ПКМ пустой рукой, чтобы забрать.")).withStyle(ChatFormatting.GRAY), true);
      }
   }

   // --------------------------------------------------------------------------
   // 2. ALARM BEACON & SIREN
   // --------------------------------------------------------------------------
   public static void useAlarm(ServerPlayer sp, BlockPos pos) {
      if (!(sp.level() instanceof ServerLevel sl) || !(sl.getBlockEntity(pos) instanceof AlarmBE be)) {
         return;
      }
      BlockState state = sl.getBlockState(pos);
      if (!(state.getBlock() instanceof AlarmBlock)) {
         return;
      }
      if (!be.canUse(sp)) {
         sp.displayClientMessage(L.c(L.k("Заперто. Владелец: ") + be.ownerName).withStyle(ChatFormatting.RED), true);
         return;
      }
      boolean nowOn = !state.getValue(AlarmBlock.ACTIVE);
      be.manual = nowOn;
      if (!nowOn) {
         be.until = 0L;
      }
      be.setChanged();
      AlarmBlock.setActive(sl, pos, state, nowOn);
      if (nowOn) {
         AdvService.onAlarmTriggered(sp);
      }
      sp.displayClientMessage(L.c(nowOn ? L.k("Тревога включена!") : L.k("Тревога отключена.")).withStyle(nowOn ? ChatFormatting.RED : ChatFormatting.GREEN), true);
   }

   // --------------------------------------------------------------------------
   // 3. INSPECTOR'S DESK (4 STAMP SLOTS + 6 PAPER SLOTS)
   // --------------------------------------------------------------------------
   static DeskBE desk(ServerPlayer sp, BlockPos pos) {
      return sp.level().getBlockEntity(pos) instanceof DeskBE d
            && sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0
         ? d
         : null;
   }

   public static void useDesk(ServerPlayer sp, BlockPos pos) {
      DeskBE d = desk(sp, pos);
      if (d == null) {
         return;
      }
      if (!d.canUse(sp)) {
         sp.displayClientMessage(L.c(L.k("Заперто. Владелец: ") + d.ownerName).withStyle(ChatFormatting.RED), true);
         return;
      }
      ItemStack held = sp.getMainHandItem();
      if (!sp.isSecondaryUseActive() && !held.isEmpty()) {
         if (DeskBE.fitsStamp(held)) {
            for (int i = 0; i < DeskBE.STAMP_SLOTS; i++) {
               if (d.stamps[i].isEmpty()) {
                  d.stamps[i] = held.split(1);
                  d.sync();
                  sp.level().playSound(null, pos, (SoundEvent)ModSounds.CLICK.get(), SoundSource.BLOCKS, 0.7F, 1.1F);
                  sp.displayClientMessage(L.c(L.k("Печать поставлена в подставку стола.")).withStyle(ChatFormatting.GREEN), true);
                  return;
               }
            }
            sp.displayClientMessage(L.c(L.k("Все 4 слота под печати заняты.")).withStyle(ChatFormatting.YELLOW), true);
            sendDesk(sp, d);
            return;
         }
         if (DeskBE.fitsPaper(held)) {
            if (d.papers.size() < DeskBE.PAPER_SLOTS) {
               d.papers.add(held.split(1));
               d.sync();
               sp.level().playSound(null, pos, (SoundEvent)ModSounds.PAPER.get(), SoundSource.BLOCKS, 0.7F, 1.0F);
               sp.displayClientMessage(L.c(L.k("Документ положен на стол.")).withStyle(ChatFormatting.GREEN), true);
               return;
            }
            sp.displayClientMessage(L.c(L.k("На столе уже максимум бумаг (6).")).withStyle(ChatFormatting.YELLOW), true);
            sendDesk(sp, d);
            return;
         }
      }
      sendDesk(sp, d);
   }

   public static void sendDesk(ServerPlayer sp, DeskBE d) {
      CompoundTag t = new CompoundTag();
      BlockPos p = d.getBlockPos();
      t.putInt("X", p.getX());
      t.putInt("Y", p.getY());
      t.putInt("Z", p.getZ());
      t.putString("Label", d.label);
      t.putString("Members", d.membersText());
      t.putBoolean("Locked", d.locked);
      t.putString("Owner", d.ownerName);
      t.putBoolean("IsOwner", d.isOwner(sp));

      ListTag sl = new ListTag();
      for (int i = 0; i < DeskBE.STAMP_SLOTS; i++) {
         CompoundTag e = new CompoundTag();
         if (!d.stamps[i].isEmpty()) {
            e.putBoolean("Has", true);
            e.putString("Name", L.s(d.stamps[i].getHoverName()));
            e.putInt("Color", d.stampColorOf(d.stamps[i]) & 0xFFFFFF);
         }
         sl.add(e);
      }
      t.put("Stamps", sl);

      ListTag pl = new ListTag();
      for (ItemStack s : d.papers) {
         CompoundTag e = new CompoundTag();
         e.putString("Name", L.s(s.getHoverName()));
         e.putBoolean("Stampable", s.getItem() instanceof DocumentItem || s.getItem() instanceof PassportItem);
         pl.add(e);
      }
      t.put("Papers", pl);
      BureauService.send(sp, "desk", t);
   }

   public static void handleDesk(ServerPlayer sp, String action, CompoundTag t) {
      DeskBE d = desk(sp, new BlockPos(t.getInt("X"), t.getInt("Y"), t.getInt("Z")));
      if (d == null || !d.canUse(sp)) {
         return;
      }
      switch (action) {
         case "desk_take_stamp": {
            int idx = t.getInt("Slot");
            if (idx >= 0 && idx < DeskBE.STAMP_SLOTS && !d.stamps[idx].isEmpty()) {
               PaperService.give(sp, d.stamps[idx]);
               d.stamps[idx] = ItemStack.EMPTY;
               d.sync();
               sp.level().playSound(null, d.getBlockPos(), (SoundEvent)ModSounds.CLICK.get(), SoundSource.BLOCKS, 0.7F, 0.9F);
            }
            sendDesk(sp, d);
            break;
         }
         case "desk_take_paper": {
            int idx = t.getInt("Slot");
            if (idx >= 0 && idx < d.papers.size()) {
               ItemStack out = d.papers.remove(idx);
               PaperService.give(sp, out);
               d.sync();
               sp.level().playSound(null, d.getBlockPos(), (SoundEvent)ModSounds.PAPER.get(), SoundSource.BLOCKS, 0.7F, 0.95F);
            }
            sendDesk(sp, d);
            break;
         }
         case "desk_put_hand": {
            ItemStack held = sp.getMainHandItem();
            if (DeskBE.fitsStamp(held)) {
               for (int i = 0; i < DeskBE.STAMP_SLOTS; i++) {
                  if (d.stamps[i].isEmpty()) {
                     d.stamps[i] = held.split(1);
                     d.sync();
                     break;
                  }
               }
            } else if (DeskBE.fitsPaper(held) && d.papers.size() < DeskBE.PAPER_SLOTS) {
               d.papers.add(held.split(1));
               d.sync();
            }
            sendDesk(sp, d);
            break;
         }
         case "desk_stamp_top": {
            int idx = t.getInt("Slot");
            if (idx >= 0 && idx < DeskBE.STAMP_SLOTS && !d.stamps[idx].isEmpty() && !d.papers.isEmpty()) {
               ItemStack top = d.papers.get(d.papers.size() - 1);
               if (DocService.stampStack(sp, top, d.stamps[idx])) {
                  d.sync();
               }
            } else {
               DocService.err(sp, L.k("Положите документ на стол, чтобы проштамповать его."));
            }
            sendDesk(sp, d);
            break;
         }
         case "desk_verdict": {
            String v = t.getString("Verdict");
            String verdictId;
            if ("exit".equals(v)) {
               verdictId = ru.realdocs.model.StampModel.ID_EXIT;
            } else if ("denied".equals(v)) {
               verdictId = ru.realdocs.model.StampModel.ID_DENIED;
            } else if ("approved".equals(v)) {
               verdictId = ru.realdocs.model.StampModel.ID_APPROVED;
            } else {
               verdictId = t.getBoolean("Approved")
                  ? ru.realdocs.model.StampModel.ID_APPROVED
                  : ru.realdocs.model.StampModel.ID_DENIED;
            }
            if (!d.papers.isEmpty()) {
               ItemStack top = d.papers.get(d.papers.size() - 1);
               if (DocService.stampBuiltinVerdict(sp, top, verdictId)) {
                  d.sync();
               }
            } else {
               DocService.err(sp, L.k("Положите документ или паспорт на стол, чтобы проштамповать его."));
            }
            sendDesk(sp, d);
            break;
         }
         case "desk_next_queue": {
            QueueService.callNextFromDesk(sp, d.getBlockPos(), d.label.isBlank() ? "01" : d.label);
            break;
         }
         case "desk_save": {
            if (d.isOwner(sp)) {
               d.label = DocService.clean(t.getString("Label"), 40, false);
               d.setMembers(t.getString("Members"));
               d.locked = t.getBoolean("Locked");
               d.sync();
               DocService.ok(sp, L.k("Настройки стола сохранены."));
            }
            break;
         }
      }
   }
}
