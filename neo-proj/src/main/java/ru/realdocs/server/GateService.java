package ru.realdocs.server;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.L;
import ru.realdocs.ModSounds;
import ru.realdocs.block.AlarmBlock;
import ru.realdocs.block.TicketGateBlock;
import ru.realdocs.blockentity.GateBE;
import ru.realdocs.data.DocStore;
import ru.realdocs.data.NbtCodec;
import ru.realdocs.data.OfficeData;
import ru.realdocs.data.Tags;
import ru.realdocs.item.PassportItem;
import ru.realdocs.model.PassportModel;
import ru.realdocs.model.PassportTemplate;
import ru.realdocs.net.ArchivePackets;
import ru.realdocs.net.Net;

/** Ticket gates: check the ticket, punch or take it, give a redstone pulse. */
public final class GateService {
   public static final String PUNCH_TAG = "RealPunch";
   private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

   private GateService() {
   }

   public static void use(ServerPlayer sp, BlockPos pos) {
      if (!(sp.level().getBlockEntity(pos) instanceof GateBE g)) {
         return;
      }

      ItemStack held = sp.getMainHandItem();
      if (held.isEmpty() && sp.isSecondaryUseActive()) {
         if (g.isOwner(sp)) {
            Net.sendTo(sp, new ArchivePackets.OpenConfig(new ArchivePackets.BlockConfig(
               pos, 0, g.label, g.filter, g.membersText(), g.mode, g.pulse, g.locked, false, g.feeItem, g.feeCount, g.vaultCount
            )));
         } else {
            deny(sp, pos, L.k("Настраивать турникет может только владелец: ") + g.ownerName);
         }

         return;
      }

      if (!g.canUse(sp)) {
         deny(sp, pos, L.k("Заперто. Владелец: ") + g.ownerName);
         return;
      }

      OfficeData.WantedEntry wanted = OfficeData.get(sp.server).wantedOf(sp.getGameProfile().getName());
      if (wanted != null) {
         deny(sp, pos, L.k("В РОЗЫСКЕ: ") + wanted.reason);
         if (sp.level() instanceof ServerLevel sl) {
            for (BlockPos ap : BlockPos.betweenClosed(pos.offset(-10, -3, -10), pos.offset(10, 3, 10))) {
               if (sl.getBlockState(ap).getBlock() instanceof AlarmBlock) {
                  AlarmBlock.trigger(sl, ap.immutable(), 8);
               }
            }
         }
         return;
      }

      if (!(held.getItem() instanceof PassportItem)) {
         if (FeeUtil.active(g.feeItem, g.feeCount)) {
            if (FeeUtil.charge(sp, g.feeItem, g.feeCount)) {
               g.vaultCount += g.feeCount;
               g.passes++;
               g.setChanged();
               BlockState st = sp.level().getBlockState(pos);
               if (st.getBlock() instanceof TicketGateBlock) {
                  TicketGateBlock.pulse((ServerLevel)sp.level(), pos, st, g.pulse);
               }
               sp.level().playSound(null, pos, (SoundEvent)ModSounds.CASH.get(), SoundSource.BLOCKS, 0.85F, 1.05F);
               sp.level().playSound(null, pos, (SoundEvent)ModSounds.TURNSTILE.get(), SoundSource.BLOCKS, 0.85F, 1.0F);
               sp.displayClientMessage(L.c(L.k("Проход оплачен: ") + FeeUtil.format(g.feeItem, g.feeCount)).withStyle(ChatFormatting.GREEN), true);
            } else {
               deny(sp, pos, L.k("Приложите билет или оплатите проход: ") + FeeUtil.format(g.feeItem, g.feeCount));
            }
            return;
         }
         sp.displayClientMessage(L.c(L.k("Приложите билет к валидатору.")).withStyle(ChatFormatting.YELLOW), true);
         return;
      }

      PassportModel p = NbtCodec.readPass(held);
      if (p.format != PassportTemplate.FORMAT_TICKET) {
         deny(sp, pos, L.k("Это не билет."));
         return;
      }

      DocService.VerifyResult vr = PassportService.verify(sp.server, held);
      if (vr.status() != DocService.Status.OK) {
         deny(sp, pos, L.k("Билет недействителен") + (vr.lines().isEmpty() ? "." : ": " + vr.lines().get(0)));
         return;
      }

      if (!g.filter.isBlank()) {
         PassportTemplate t = DocStore.get(sp.server).templates.get(p.templateId);
         String hay = t == null ? "" : (t.name + " " + t.org + " " + t.title + " " + t.id).toLowerCase(Locale.ROOT);
         boolean ok = false;

         for (String f : g.filter.toLowerCase(Locale.ROOT).split(",")) {
            if (!f.isBlank() && hay.contains(f.strip())) {
               ok = true;
            }
         }

         if (!ok) {
            deny(sp, pos, L.k("Этот билет не подходит для прохода здесь."));
            return;
         }
      }

      String where = g.label.isEmpty() ? L.k("турникет") : g.label;
      String now = java.time.LocalDateTime.now().format(DATE);
      if (g.mode == GateBE.MODE_PUNCH) {
         CompoundTag punch = Tags.element(held, PUNCH_TAG);
         if (punch != null) {
            deny(sp, pos, L.k("Билет уже использован: ") + punch.getString("Gate") + ", " + punch.getString("Date"));
            return;
         }

         Tags.update(held, t -> {
            CompoundTag c = new CompoundTag();
            c.putString("Gate", where);
            c.putString("Date", now);
            t.put(PUNCH_TAG, c);
         });
      } else if (g.mode == GateBE.MODE_TAKE && !sp.getAbilities().instabuild) {
         held.shrink(1);
      }

      BlockState state = sp.level().getBlockState(pos);
      if (state.getBlock() instanceof TicketGateBlock) {
         TicketGateBlock.pulse((ServerLevel)sp.level(), pos, state, g.pulse);
      }

      g.passes++;
      g.setChanged();
      sp.level().playSound(null, pos, (SoundEvent)ModSounds.TURNSTILE.get(), SoundSource.BLOCKS, 0.85F, 1.0F);
      sp.displayClientMessage(L.c(L.k("Проход разрешён") + (g.label.isEmpty() ? "" : " · " + g.label)).withStyle(ChatFormatting.GREEN), true);
   }

   private static void deny(ServerPlayer sp, BlockPos pos, String why) {
      sp.level().playSound(null, pos, (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
      sp.displayClientMessage(L.c(why).withStyle(ChatFormatting.RED), true);
   }

   public static void collectVault(ServerPlayer sp, CompoundTag t) {
      BlockPos pos = BlockPos.of(t.getLong("Pos"));
      if (sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) return;
      if (!(sp.level().getBlockEntity(pos) instanceof GateBE g) || !g.isOwner(sp)) return;
      if (g.vaultCount <= 0) {
         DocService.err(sp, L.k("Касса турникета пуста."));
         return;
      }
      int amt = g.vaultCount;
      g.vaultCount = 0;
      g.setChanged();
      FeeUtil.giveCurrency(sp, g.feeItem, amt);
      sp.level().playSound(null, pos, (SoundEvent)ModSounds.CASH.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
      DocService.ok(sp, L.k("Получена выручка турникета: ") + FeeUtil.format(g.feeItem, amt));
   }

}
