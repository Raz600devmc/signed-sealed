package ru.realdocs.server;

import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.L;
import ru.realdocs.ModSounds;
import ru.realdocs.block.MultiPartBlock;
import ru.realdocs.block.QueueDisplayBlock;
import ru.realdocs.blockentity.QueueDisplayBE;
import ru.realdocs.data.OfficeData;

/**
 * Electronic Queue Server Logic:
 * - Citizens click Queue Terminal to draw a numbered paper queue ticket (A-01, A-02...)
 * - Inspectors click Queue Display OR "Next!" on Inspector's Desk to advance the queue,
 *   ring the service bell, update all linked LED display boards (including 2x2 call history!), and announce!
 * - Owners Shift+Right-Click Queue Display to open the full QueueDisplayConfigScreen (size 1x1/2x1/3x1/2x2,
 *   channel, window number, custom header title, LED color theme, and reset).
 */
public final class QueueService {
   private static final String[] CHANNELS = {"A", "B", "C", "D"};

   private QueueService() {
   }

   public static void useTerminal(ServerPlayer sp, BlockPos pos) {
      if (!(sp.level() instanceof ServerLevel sl) || !(sl.getBlockEntity(pos) instanceof QueueDisplayBE be)) return;

      if (sp.isSecondaryUseActive() && be.canUse(sp)) {
         String next = nextChannel(be.queueId);
         be.queueId = next;
         be.sync();
         sl.playSound(null, pos, (SoundEvent)ModSounds.CLICK.get(), SoundSource.BLOCKS, 0.7F, 1.2F);
         sp.displayClientMessage(L.c(L.k("Канал очереди терминала: ") + next).withStyle(ChatFormatting.AQUA), true);
         return;
      }

      OfficeData od = OfficeData.get(sp.server);
      OfficeData.QueueState q = od.queueOf(be.queueId);
      q.issued = (q.issued % 99) + 1;
      int num = q.issued;
      q.holders.put(num, sp.getGameProfile().getName());
      while (q.holders.size() > 60) {
         q.holders.remove(q.holders.keySet().iterator().next());
      }
      od.setDirty();

      String ticketCode = q.id + "-" + String.format("%02d", num);
      ItemStack stub = new ItemStack(Items.PAPER);
      stub.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, L.c(L.k("Талон очереди ") + ticketCode).withStyle(ChatFormatting.GOLD));
      PaperService.give(sp, stub);

      sl.playSound(null, pos, (SoundEvent)ModSounds.PRINT.get(), SoundSource.BLOCKS, 0.55F, 1.35F);
      sp.sendSystemMessage(
         L.c("🎫 " + L.k("Ваш талон электронной очереди: ") + ticketCode + L.k(" (сейчас обслуживается: ")
            + (q.called > 0 ? q.id + "-" + String.format("%02d", q.called) : "—") + ")").withStyle(ChatFormatting.YELLOW)
      );
      sp.displayClientMessage(L.c(L.k("Выдан талон: ") + ticketCode).withStyle(ChatFormatting.GREEN), true);
   }

   public static void useDisplay(ServerPlayer sp, BlockPos pos) {
      if (!(sp.level() instanceof ServerLevel sl) || !(sl.getBlockEntity(pos) instanceof QueueDisplayBE be)) return;

      if (!be.canUse(sp)) {
         OfficeData.QueueState q = OfficeData.get(sp.server).queueOf(be.queueId);
         String cur = q.called > 0 ? q.id + "-" + String.format("%02d", q.called) : "—";
         sp.displayClientMessage(L.c(L.k("Очередь ") + q.id + L.k(": номер ") + cur + L.k(" → Окно ") + be.currentWin).withStyle(ChatFormatting.AQUA), true);
         return;
      }

      if (sp.isSecondaryUseActive()) {
         sendConfig(sp, pos, be);
         return;
      }

      callNext(sp, sl, pos, be.queueId, be.windowNo);
   }

   public static void sendConfig(ServerPlayer sp, BlockPos pos, QueueDisplayBE be) {
      OfficeData.QueueState q = OfficeData.get(sp.server).queueOf(be.queueId);
      CompoundTag t = new CompoundTag();
      t.putLong("Pos", pos.asLong());
      t.putString("QueueId", be.queueId);
      t.putString("WinNo", be.windowNo);
      t.putString("Title", be.title);
      t.putInt("BW", be.boardW);
      t.putInt("BH", be.boardH);
      t.putInt("Col", be.ledColor);
      t.putInt("Issued", q.issued);
      t.putInt("Called", q.called);
      t.putString("Members", be.membersText());
      t.putBoolean("Locked", be.locked);
      t.putBoolean("IsOwner", be.isOwner(sp));
      BureauService.send(sp, "queue_cfg", t);
   }

   public static void handle(ServerPlayer sp, String action, CompoundTag t) {
      BlockPos pos = BlockPos.of(t.getLong("Pos"));
      if (!(sp.level() instanceof ServerLevel sl) || !sl.isLoaded(pos)
         || sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 100.0
         || !(sl.getBlockEntity(pos) instanceof QueueDisplayBE be) || !be.canUse(sp)) {
         return;
      }
      BlockState st = sl.getBlockState(pos);
      if (!(st.getBlock() instanceof QueueDisplayBlock)) return;

      switch (action) {
         case "queue_save": {
            String qid = DocService.clean(t.getString("QueueId"), 4, false).toUpperCase(java.util.Locale.ROOT);
            if (qid.isEmpty()) qid = "A";
            String win = DocService.clean(t.getString("WinNo"), 4, false);
            if (win.isEmpty()) win = "01";
            String title = DocService.clean(t.getString("Title"), 24, false);
            int nw = Math.max(1, Math.min(3, t.getInt("BW")));
            int nh = Math.max(1, Math.min(2, t.getInt("BH")));
            if (nw == 1 && nh == 2) nh = 1; // supported sizes: 1x1, 2x1, 3x1, 2x2
            if (nw == 3 && nh == 2) nh = 1;
            int col = Math.max(0, Math.min(3, t.getInt("Col")));

            Direction facing = st.getValue(HorizontalDirectionalBlock.FACING);
            if (nw != be.boardW || nh != be.boardH) {
               if (!MultiPartBlock.canResizeSpan(sl, pos, facing, nw, nh)) {
                  DocService.err(sp, L.k("Недостаточно свободного места для размера ") + nw + "×" + nh + L.k(" (уберите блоки справа/сверху)."));
                  return;
               }
               MultiPartBlock.resizeSpan(sl, pos, facing, be.boardW, be.boardH, nw, nh, MultiPartBlock.KIND_DISPLAY);
               be.boardW = nw;
               be.boardH = nh;
            }
            be.queueId = qid;
            be.windowNo = win;
            be.currentWin = win;
            be.title = title;
            be.ledColor = col;
            if (be.isOwner(sp)) {
               be.setMembers(t.getString("Members"));
               be.locked = t.getBoolean("Locked");
            }
            be.sync();
            sl.playSound(null, pos, (SoundEvent)ModSounds.CLICK.get(), SoundSource.BLOCKS, 0.75F, 1.15F);
            DocService.ok(sp, L.k("Настройки табло сохранены (") + be.boardW + "×" + be.boardH + ").");
            sendConfig(sp, pos, be);
            break;
         }
         case "queue_call": {
            callNext(sp, sl, pos, be.queueId, be.windowNo);
            sendConfig(sp, pos, be);
            break;
         }
         case "queue_reset": {
            OfficeData od = OfficeData.get(sp.server);
            OfficeData.QueueState q = od.queueOf(be.queueId);
            q.issued = 0;
            q.called = 0;
            q.calledPlayer = "";
            q.holders.clear();
            od.setDirty();

            Set<BlockPos> loaded = QueueDisplayBE.loadedIn(sl.dimension());
            if (loaded != null) {
               for (BlockPos bp : loaded) {
                  if (sl.isLoaded(bp) && sl.getBlockState(bp).getBlock() instanceof QueueDisplayBlock
                     && sl.getBlockEntity(bp) instanceof QueueDisplayBE d && d.queueId.equalsIgnoreCase(q.id)) {
                     d.currentNum = 0;
                     d.history.clear();
                     d.sync();
                  }
               }
            }
            sl.playSound(null, pos, (SoundEvent)ModSounds.CLICK.get(), SoundSource.BLOCKS, 0.8F, 0.85F);
            DocService.ok(sp, L.k("Очередь ") + q.id + L.k(" сброшена (00)."));
            sendConfig(sp, pos, be);
            break;
         }
      }
   }

   /** Advances queue channel (used by QueueDisplayBlock and Inspector's Desk "Next!" button). */
   public static void callNext(ServerPlayer inspector, ServerLevel sl, BlockPos origin, String queueId, String windowNo) {
      OfficeData od = OfficeData.get(inspector.server);
      OfficeData.QueueState q = od.queueOf(queueId);
      if (q.issued <= 0) {
         inspector.displayClientMessage(L.c(L.k("Очередь ") + q.id + L.k(" пуста — никто не взял талон.")).withStyle(ChatFormatting.YELLOW), true);
         return;
      }
      int next = q.called < q.issued ? q.called + 1 : 1;
      if (q.called >= q.issued && q.issued < 99) {
         inspector.displayClientMessage(L.c(L.k("Все выданные талоны (") + q.id + "-" + String.format("%02d", q.issued) + L.k(") уже вызваны.")).withStyle(ChatFormatting.YELLOW), true);
         return;
      }
      q.called = next;
      q.calledWindow = (windowNo == null || windowNo.isBlank()) ? "01" : windowNo;
      q.calledPlayer = q.holders.getOrDefault(next, "");
      od.setDirty();

      String code = q.id + "-" + String.format("%02d", next);
      long flashUntil = sl.getGameTime() + 60L;

      Set<BlockPos> loaded = QueueDisplayBE.loadedIn(sl.dimension());
      if (loaded != null) {
         for (BlockPos bp : loaded) {
            if (sl.isLoaded(bp) && sl.getBlockState(bp).getBlock() instanceof QueueDisplayBlock
               && sl.getBlockEntity(bp) instanceof QueueDisplayBE d && d.queueId.equalsIgnoreCase(q.id)) {
               d.currentNum = next;
               d.currentWin = q.calledWindow;
               d.flashUntil = flashUntil;
               d.pushHistory(code, q.calledWindow);
               d.sync();
               sl.playSound(null, bp, (SoundEvent)ModSounds.INTERCOM_BELL.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
            }
         }
      }
      sl.playSound(null, origin, (SoundEvent)ModSounds.INTERCOM_BELL.get(), SoundSource.BLOCKS, 0.9F, 1.05F);

      String announce = "🔔 " + L.k("[Очередь] Талон ") + code + L.k(" → пройдите к окну ") + q.calledWindow
         + (q.calledPlayer.isEmpty() ? "" : " (" + q.calledPlayer + ")");
      for (ServerPlayer p : sl.players()) {
         if (p.distanceToSqr(origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5) <= 28.0 * 28.0
            || p.getGameProfile().getName().equalsIgnoreCase(q.calledPlayer)) {
            p.sendSystemMessage(L.c(announce).withStyle(ChatFormatting.GOLD));
            p.displayClientMessage(L.c(announce).withStyle(ChatFormatting.GREEN), true);
         }
      }
   }

   public static void callNextFromDesk(ServerPlayer inspector, BlockPos deskPos, String fallbackWindow) {
      if (!(inspector.level() instanceof ServerLevel sl)) return;
      String qid = "A";
      String win = (fallbackWindow != null && !fallbackWindow.isBlank()) ? fallbackWindow : "01";
      double best = 144.0;
      Set<BlockPos> loaded = QueueDisplayBE.loadedIn(sl.dimension());
      if (loaded != null) {
         for (BlockPos bp : loaded) {
            double d2 = bp.distSqr(deskPos);
            if (d2 < best && sl.isLoaded(bp) && sl.getBlockState(bp).getBlock() instanceof QueueDisplayBlock
               && sl.getBlockEntity(bp) instanceof QueueDisplayBE qbe) {
               best = d2;
               qid = qbe.queueId;
               win = qbe.windowNo;
            }
         }
      }
      callNext(inspector, sl, deskPos, qid, win);
   }

   private static String nextChannel(String cur) {
      for (int i = 0; i < CHANNELS.length; i++) {
         if (CHANNELS[i].equalsIgnoreCase(cur)) {
            return CHANNELS[(i + 1) % CHANNELS.length];
         }
      }
      return CHANNELS[0];
   }
}
