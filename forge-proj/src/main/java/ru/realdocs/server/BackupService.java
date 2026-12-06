package ru.realdocs.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;
import ru.realdocs.L;

/**
 * Automatic rolling atomic backups for ALL signedsealed*.dat world data files:
 * - Backs up on server start, on stop, on periodic 15-minute timer & world saves, and on /seal backup.
 * - Uses atomic write (copy to .tmp then rename) so a server crash can never corrupt a snapshot.
 * - Keeps the latest 25 snapshots and automatically restores any missing signedsealed*.dat on startup.
 */
public final class BackupService {
   private static final Logger LOG = LogUtils.getLogger();
   private static final String PRIMARY = "signedsealed.dat";
   private static final int KEEP = 25;
   private static final long PERIOD_MS = 15L * 60L * 1000L;
   private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
   private static long lastBackup;
   private static int tickCounter;

   private BackupService() {
   }

   static Path dataDir(MinecraftServer server) {
      return server.getWorldPath(LevelResource.ROOT).resolve("data");
   }

   static Path backupDir(MinecraftServer server) {
      return server.getWorldPath(LevelResource.ROOT).resolve("signedsealed_backups");
   }

   private static List<Path> findModDatFiles(Path dir) throws IOException {
      List<Path> out = new ArrayList<>();
      if (!Files.isDirectory(dir)) {
         return out;
      }
      try (Stream<Path> s = Files.list(dir)) {
         s.filter(Files::isRegularFile)
            .filter(p -> {
               String n = p.getFileName().toString().toLowerCase();
               return n.startsWith("signedsealed") && n.endsWith(".dat");
            })
            .sorted(Comparator.comparing(p -> p.getFileName().toString()))
            .forEach(out::add);
      }
      return out;
   }

   @SubscribeEvent
   public static void onAboutToStart(ServerAboutToStartEvent event) {
      restoreIfMissing(event.getServer());
   }

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent event) {
      MinecraftServer server = event.getServer();
      tickCounter = 0;
      int made = backup(server, "start");
      if (made < 0) {
         LOG.warn("[Signed & Sealed] Could not back up signedsealed*.dat files.");
      } else {
         LOG.info("[Signed & Sealed] Backed up {} .dat file(s) to {} ({} snapshots kept).", made, backupDir(server), countBackups(server));
      }
   }

   @SubscribeEvent
   public static void onServerTick(TickEvent.ServerTickEvent event) {
      if (event.phase != TickEvent.Phase.END) {
         return;
      }
      // Check every 60 seconds (1200 ticks) so auto-backups run reliably even if world autosave is disabled
      if (++tickCounter < 1200) {
         return;
      }
      tickCounter = 0;
      MinecraftServer server = event.getServer();
      if (server != null && System.currentTimeMillis() - lastBackup >= PERIOD_MS) {
         server.overworld().getDataStorage().save();
         backup(server, "auto");
      }
   }

   @SubscribeEvent
   public static void onSave(LevelEvent.Save event) {
      if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
         if (System.currentTimeMillis() - lastBackup >= PERIOD_MS) {
            backup(level.getServer(), "save");
         }
      }
   }

   @SubscribeEvent
   public static void onStopped(ServerStoppedEvent event) {
      backup(event.getServer(), "stop");
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
      d.register(
         Commands.literal("seal")
            .then(
               Commands.literal("backup")
                  .requires(s -> s.hasPermission(3))
                  .executes(c -> runManualBackup(c.getSource()))
                  .then(Commands.literal("list").executes(c -> {
                     CommandSourceStack src = c.getSource();
                     List<Path> all = listBackups(src.getServer());
                     if (all.isEmpty()) {
                        src.sendSuccess(() -> L.c(L.k("Резервных копий пока нет.")), false);
                     } else {
                        String latest = all.get(all.size() - 1).getFileName().toString();
                        src.sendSuccess(
                           () -> L.c(L.k("Резервных копий (.dat): ") + all.size() + L.k(" · последняя: ") + latest),
                           false
                        );
                     }
                     return 1;
                  }))
            )
      );
   }

   private static int runManualBackup(CommandSourceStack src) {
      MinecraftServer server = src.getServer();
      server.overworld().getDataStorage().save();
      int made = backup(server, "manual");
      if (made < 0) {
         src.sendFailure(L.c(L.k("Не удалось сделать резервную копию, подробности в логе сервера.")));
         return 0;
      }
      int kept = countBackups(server);
      src.sendSuccess(
         () -> L.c(L.k("Резервная копия сохранена: файлов — ") + made + L.k(", всего копий в signedsealed_backups — ") + kept + "."),
         true
      );
      return 1;
   }

   /** Atomically backs up every signedsealed*.dat file in world/data/. @return count copied, or -1 on error. */
   public static synchronized int backup(MinecraftServer server, String reason) {
      lastBackup = System.currentTimeMillis();
      Path data = dataDir(server);
      List<Path> datFiles;
      try {
         datFiles = findModDatFiles(data);
      } catch (IOException e) {
         LOG.error("[Signed & Sealed] Could not scan data dir {}", data, e);
         return -1;
      }
      if (datFiles.isEmpty()) {
         return 0;
      }

      Path root = backupDir(server);
      String name = LocalDateTime.now().format(STAMP) + "_" + reason;
      Path tmpDir = root.resolve(name + ".tmp");
      Path finalDir = root.resolve(name);
      int n = 0;

      try {
         Files.createDirectories(tmpDir);
         for (Path src : datFiles) {
            if (Files.exists(src) && Files.size(src) > 0) {
               Files.copy(src, tmpDir.resolve(src.getFileName()), StandardCopyOption.REPLACE_EXISTING);
               n++;
            }
         }
         if (n == 0) {
            deleteTree(tmpDir);
            return 0;
         }
         try {
            Files.move(tmpDir, finalDir, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch (IOException fallback) {
            Files.move(tmpDir, finalDir, StandardCopyOption.REPLACE_EXISTING);
         }
         prune(server);
         return n;
      } catch (IOException e) {
         LOG.error("[Signed & Sealed] Backup to {} failed", finalDir, e);
         try {
            deleteTree(tmpDir);
         } catch (IOException ignored) {
         }
         return -1;
      }
   }

   private static List<Path> listBackups(MinecraftServer server) {
      List<Path> out = new ArrayList<>();
      Path root = backupDir(server);
      if (Files.isDirectory(root)) {
         try (Stream<Path> s = Files.list(root)) {
            s.filter(Files::isDirectory)
               .filter(p -> !p.getFileName().toString().endsWith(".tmp"))
               .filter(p -> {
                  try {
                     return !findModDatFiles(p).isEmpty();
                  } catch (IOException e) {
                     return false;
                  }
               })
               .forEach(out::add);
         } catch (IOException e) {
            LOG.warn("[Signed & Sealed] Cannot list backups", e);
         }
      }
      out.sort(Comparator.comparing(p -> p.getFileName().toString()));
      return out;
   }

   private static int countBackups(MinecraftServer server) {
      return listBackups(server).size();
   }

   private static void prune(MinecraftServer server) throws IOException {
      List<Path> all = listBackups(server);
      for (int i = 0; i < all.size() - KEEP; i++) {
         deleteTree(all.get(i));
      }
   }

   private static void deleteTree(Path dir) throws IOException {
      if (!Files.exists(dir)) {
         return;
      }
      try (Stream<Path> s = Files.walk(dir)) {
         for (Path p : s.sorted(Comparator.reverseOrder()).toList()) {
            Files.deleteIfExists(p);
         }
      }
   }

   private static void restoreIfMissing(MinecraftServer server) {
      Path data = dataDir(server);
      List<Path> all = listBackups(server);
      if (all.isEmpty()) {
         return;
      }
      Path latest = all.get(all.size() - 1);
      try {
         List<Path> backed = findModDatFiles(latest);
         List<String> restored = new ArrayList<>();
         for (Path src : backed) {
            Path dst = data.resolve(src.getFileName());
            boolean missingOrEmpty = !Files.exists(dst) || Files.size(dst) == 0L;
            if (missingOrEmpty) {
               Files.createDirectories(data);
               Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
               restored.add(src.getFileName().toString());
            }
         }
         if (!restored.isEmpty()) {
            LOG.warn("==============================================================");
            LOG.warn("[Signed & Sealed] Restored missing/corrupted .dat file(s): {}", String.join(", ", restored));
            LOG.warn("[Signed & Sealed] Source backup: {}", latest.getFileName());
            LOG.warn("==============================================================");
         }
      } catch (IOException e) {
         LOG.error("[Signed & Sealed] Failed to restore .dat files from {}", latest, e);
      }
   }
}
