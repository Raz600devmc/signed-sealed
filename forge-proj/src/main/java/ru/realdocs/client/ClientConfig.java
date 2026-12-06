package ru.realdocs.client;

import com.mojang.logging.LogUtils;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import ru.realdocs.client.ui.ClippyHelper;

/**
 * Lightweight, frame-0 readable client configuration stored in {@code config/signedsealed-client.toml}.
 * All retro presentation features default to {@code false} so modpacks and vanilla menus stay untouched
 * until the player opts in via Mods -> Signed & Sealed -> Config or OfficeOS 98 Settings.
 */
public final class ClientConfig {
   private static final Logger LOG = LogUtils.getLogger();
   private static final String FILE_NAME = "signedsealed-client.toml";

   public static boolean retroLoadingScreen = false;
   public static boolean retroStartupIntro = false;
   public static boolean retroWorldLoading = false;
   public static boolean customTitleScreen = false;
   public static boolean titleScreenMusic = false;
   public static int titleMusicVolume = 75;
   public static boolean clippyEnabled = true;

   private static boolean loaded = false;

   private ClientConfig() {
   }

   public static Path path() {
      return FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
   }

   public static synchronized void load() {
      if (loaded) {
         return;
      }
      loaded = true;
      Path p = path();
      if (!Files.exists(p)) {
         ClippyHelper.enabled = clippyEnabled;
         save();
         return;
      }
      try {
         List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
         for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("[")) {
               continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
               continue;
            }
            String key = line.substring(0, eq).trim();
            String val = line.substring(eq + 1).trim();
            int hash = val.indexOf('#');
            if (hash >= 0) {
               val = val.substring(0, hash).trim();
            }
            switch (key) {
               case "retroLoadingScreen" -> retroLoadingScreen = Boolean.parseBoolean(val);
               case "retroStartupIntro" -> retroStartupIntro = Boolean.parseBoolean(val);
               case "retroWorldLoading" -> retroWorldLoading = Boolean.parseBoolean(val);
               case "customTitleScreen" -> customTitleScreen = Boolean.parseBoolean(val);
               case "titleScreenMusic" -> titleScreenMusic = Boolean.parseBoolean(val);
               case "titleMusicVolume" -> titleMusicVolume = clampVolume(parseInt(val, 75));
               case "clippyEnabled" -> clippyEnabled = Boolean.parseBoolean(val);
               default -> {
               }
            }
         }
      } catch (Exception e) {
         LOG.warn("[Signed & Sealed] Failed to read {}: {}", FILE_NAME, e.getMessage());
      }
      ClippyHelper.enabled = clippyEnabled;
   }

   public static synchronized void save() {
      titleMusicVolume = clampVolume(titleMusicVolume);
      ClippyHelper.enabled = clippyEnabled;
      StringBuilder sb = new StringBuilder();
      sb.append("# Signed & Sealed — Client Configuration\n");
      sb.append("# All retro presentation options are disabled by default.\n");
      sb.append("# You can also change them in-game via Mods -> Signed & Sealed -> Config.\n\n");
      sb.append("[retro]\n");
      sb.append("# Replace the Minecraft/Forge startup loading screen with the nostalgic OfficeOS 98 CRT monitor (applies on next launch).\n");
      sb.append("retroLoadingScreen = ").append(retroLoadingScreen).append('\n');
      sb.append("# Play the skippable BIOS + OfficeOS 98 CRT startup intro when the main menu opens.\n");
      sb.append("retroStartupIntro = ").append(retroStartupIntro).append('\n');
      sb.append("# Show the nostalgic OfficeOS 98 CRT window while loading a world or connecting to a server.\n");
      sb.append("retroWorldLoading = ").append(retroWorldLoading).append('\n');
      sb.append("# Replace the vanilla main menu panorama with the dusk border-checkpoint booth background.\n");
      sb.append("customTitleScreen = ").append(customTitleScreen).append('\n');
      sb.append("# Play the original \"Checkpoint Duty\" theme on the title and menu screens.\n");
      sb.append("titleScreenMusic = ").append(titleScreenMusic).append('\n');
      sb.append("# Title screen music volume percentage (0..100).\n");
      sb.append("titleMusicVolume = ").append(titleMusicVolume).append('\n');
      sb.append('\n');
      sb.append("[office]\n");
      sb.append("# Show the Clippy paperclip assistant inside the OfficeOS 98 computer.\n");
      sb.append("clippyEnabled = ").append(clippyEnabled).append('\n');
      try {
         Path p = path();
         Files.createDirectories(p.getParent());
         Files.writeString(p, sb.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         LOG.warn("[Signed & Sealed] Failed to save {}: {}", FILE_NAME, e.getMessage());
      }
      TitleThemeHandler.onConfigChanged();
   }

   public static void setAllRetro(boolean enabled) {
      retroLoadingScreen = enabled;
      retroStartupIntro = enabled;
      retroWorldLoading = enabled;
      customTitleScreen = enabled;
      titleScreenMusic = enabled;
   }

   public static boolean anyRetroEnabled() {
      return retroLoadingScreen || retroStartupIntro || retroWorldLoading || customTitleScreen || titleScreenMusic;
   }

   public static float musicGain() {
      return clampVolume(titleMusicVolume) / 100.0F;
   }

   private static int clampVolume(int v) {
      return Math.max(0, Math.min(100, v));
   }

   private static int parseInt(String s, int def) {
      try {
         return Integer.parseInt(s);
      } catch (NumberFormatException e) {
         return def;
      }
   }
}
