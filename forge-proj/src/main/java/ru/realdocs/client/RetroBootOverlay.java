package ru.realdocs.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import ru.realdocs.L;
import ru.realdocs.RealDocs;

/**
 * Cozy, eye-friendly nostalgic 1998 CRT boot & world-loading overlay ("OfficeOS 98 / REALDOCS BIOS").
 * - Respects {@link ClientConfig#retroStartupIntro} and {@link ClientConfig#retroWorldLoading} independently.
 * - Supports live on-demand replay via {@link #startPreview()} from the Client Config screen.
 */
public final class RetroBootOverlay {
   private static boolean introFinished = false;
   private static boolean introStarted = false;
   private static long introStartNs = 0L;
   private static boolean skipping = false;
   private static long skipStartNs = 0L;
   private static boolean beepPlayed = false;
   private static boolean chimePlayed = false;
   private static boolean previewMode = false;

   private static boolean worldLoadingActive = false;
   private static long worldLoadStartNs = 0L;
   private static long worldFadeStartNs = 0L;
   private static boolean worldFadingOut = false;
   private static String lastWorldTitle = "";

   private static final double INTRO_TOTAL_SEC = 4.85;
   private static final double INTRO_FADE_START_SEC = 4.00;
   private static final double SKIP_FADE_SEC = 0.30;
   private static final double WORLD_FADE_SEC = 0.65;

   private RetroBootOverlay() {
   }

   public static boolean isIntroActive() {
      return (previewMode || ClientConfig.retroStartupIntro) && introStarted && !introFinished;
   }

   public static boolean isPreviewActive() {
      return previewMode && !introFinished;
   }

   /** Replays the full nostalgic CRT BIOS + OfficeOS 98 intro right away (used by the Config screen preview button). */
   public static void startPreview() {
      previewMode = true;
      introFinished = false;
      introStarted = true;
      introStartNs = System.nanoTime();
      skipping = false;
      beepPlayed = false;
      chimePlayed = false;
   }

   public static void markIntroDoneByLoader() {
      if (!previewMode) {
         introFinished = true;
         introStarted = true;
      }
   }

   public static boolean isMusicReady() {
      if (!ClientConfig.retroStartupIntro || introFinished || skipping) {
         return true;
      }
      if (!introStarted) {
         return false;
      }
      return (System.nanoTime() - introStartNs) >= 2_200_000_000L;
   }

   public static boolean handleSkipInput(Screen screen) {
      if ((previewMode || screen instanceof TitleScreen) && isIntroActive() && !skipping) {
         skipping = true;
         skipStartNs = System.nanoTime();
         return true;
      }
      return false;
   }

   public static boolean isWorldLoadingScreen(Screen s) {
      if (s == null) return false;
      if (s instanceof LevelLoadingScreen
         || s instanceof ReceivingLevelScreen
         || s instanceof ProgressScreen
         || s instanceof ConnectScreen) {
         return true;
      }
      String cn = s.getClass().getSimpleName();
      return "GenericDirtMessageScreen".equals(cn) || "GenericMessageScreen".equals(cn);
   }

   public static void onScreenRenderPost(Screen screen, GuiGraphics g) {
      Minecraft mc = Minecraft.getInstance();
      int w = mc.getWindow().getGuiScaledWidth();
      int h = mc.getWindow().getGuiScaledHeight();
      Font font = mc.font;

      // 0) Live preview launched from ClientConfigScreen (renders on any screen until finished/skipped)
      if (previewMode) {
         renderIntroSequence(g, font, w, h, true);
         return;
      }

      // 1) Startup retro BIOS + OfficeOS 98 intro on first TitleScreen
      if (screen instanceof TitleScreen) {
         worldLoadingActive = false;
         worldFadingOut = false;
         if (ClientConfig.retroStartupIntro && !introFinished) {
            if (mc.getOverlay() != null) {
               return;
            }
            renderIntroSequence(g, font, w, h, false);
         }
         return;
      }

      // 2) World / Server loading screen overlay
      if (ClientConfig.retroWorldLoading && isWorldLoadingScreen(screen)) {
         long now = System.nanoTime();
         if (!worldLoadingActive) {
            worldLoadingActive = true;
            worldFadingOut = false;
            worldLoadStartNs = now;
         }
         String title = screen.getTitle() == null ? "" : screen.getTitle().getString();
         if (!title.isBlank()) {
            lastWorldTitle = title;
         }
         double t = (now - worldLoadStartNs) / 1_000_000_000.0;
         float fadeIn = clamp01((float)(t / 0.22));
         renderWorldBoot(g, font, w, h, t, easeOutCubic(fadeIn), lastWorldTitle);
      } else if (worldLoadingActive) {
         worldLoadingActive = false;
         worldFadingOut = false;
      }
   }

   private static void renderIntroSequence(GuiGraphics g, Font font, int w, int h, boolean isPreview) {
      long now = System.nanoTime();
      if (!introStarted) {
         introStarted = true;
         introStartNs = now;
         beepPlayed = false;
         chimePlayed = false;
      }
      double t = (now - introStartNs) / 1_000_000_000.0;
      float alpha;
      if (skipping) {
         double st = (now - skipStartNs) / 1_000_000_000.0;
         if (st >= SKIP_FADE_SEC) {
            introFinished = true;
            skipping = false;
            if (isPreview) previewMode = false;
            return;
         }
         alpha = 1.0F - easeInOutCubic((float)(st / SKIP_FADE_SEC));
      } else if (t >= INTRO_TOTAL_SEC) {
         introFinished = true;
         if (isPreview) previewMode = false;
         return;
      } else if (t >= INTRO_FADE_START_SEC) {
         float u = (float)((t - INTRO_FADE_START_SEC) / (INTRO_TOTAL_SEC - INTRO_FADE_START_SEC));
         alpha = 1.0F - easeInOutCubic(u);
      } else {
         alpha = 1.0F;
      }

      if (!beepPlayed && t >= 0.36) {
         beepPlayed = true;
         playSoftSound(SoundEvents.NOTE_BLOCK_BIT.value(), 0.11F, 1.42F);
      }
      if (!chimePlayed && t >= 2.28) {
         chimePlayed = true;
         playSoftSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.16F, 1.04F);
      }

      renderStartupBoot(g, font, w, h, t, alpha);
   }

   /** Called from RenderGuiEvent.Post when player enters the world to smoothly dissolve the CRT screen. */
   public static void onHudRenderPost(GuiGraphics g) {
      if (!ClientConfig.retroWorldLoading) {
         worldLoadingActive = false;
         worldFadingOut = false;
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc.screen != null) {
         return;
      }
      long now = System.nanoTime();
      if (worldLoadingActive && !worldFadingOut) {
         worldLoadingActive = false;
         worldFadingOut = true;
         worldFadeStartNs = now;
         playSoftSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.13F, 1.22F);
      }
      if (!worldFadingOut) {
         return;
      }
      double ft = (now - worldFadeStartNs) / 1_000_000_000.0;
      if (ft >= WORLD_FADE_SEC) {
         worldFadingOut = false;
         return;
      }
      float alpha = 1.0F - easeOutCubic((float)(ft / WORLD_FADE_SEC));
      double totalT = (now - worldLoadStartNs) / 1_000_000_000.0;
      int w = mc.getWindow().getGuiScaledWidth();
      int h = mc.getWindow().getGuiScaledHeight();
      renderWorldBoot(g, mc.font, w, h, totalT, alpha, lastWorldTitle);
   }

   private static void renderStartupBoot(GuiGraphics g, Font font, int w, int h, double t, float masterAlpha) {
      if (masterAlpha <= 0.01F) return;
      RenderSystem.enableBlend();
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, 950.0F);

      int bezel = Math.max(10, Math.min(22, Math.min(w, h) / 22));
      int sx = bezel;
      int sy = bezel;
      int sw = Math.max(140, w - bezel * 2);
      int sh = Math.max(100, h - bezel * 2 - 12);

      drawCrtBezel(g, font, w, h, sx, sy, sw, sh, masterAlpha, t, t < 2.25);

      if (t < 0.42) {
         // Phase 1: Soft warm-ivory CRT warm-up bloom (cozy, zero eye-strain)
         g.fill(sx, sy, sx + sw, sy + sh, argb(masterAlpha, 0x10161E));
         float p = clamp01((float)(t / 0.42));
         float beamW = easeOutCubic(clamp01(p * 2.1F));
         float beamH = p < 0.34F ? 0.014F : (0.014F + 0.986F * easeOutExpo((p - 0.34F) / 0.66F));
         int bw = Math.max(4, (int)(sw * beamW));
         int bh = Math.max(2, (int)(sh * beamH));
         int bx = sx + (sw - bw) / 2;
         int by = sy + (sh - bh) / 2;
         float glow = (1.0F - p * 0.62F) * masterAlpha;
         g.fill(bx, by, bx + bw, by + bh, argb(glow * 0.24F, 0xD8E8DF));
         int coreH = Math.max(2, (int)(bh * (1.0F - p * 0.72F)));
         g.fill(bx, sy + (sh - coreH) / 2, bx + bw, sy + (sh + coreH) / 2, argb(glow * 0.62F, 0xF5EFE0));
      } else if (t < 2.25) {
         // Phase 2: Cozy warm Award-style BIOS POST screen
         drawBiosScreen(g, font, sx, sy, sw, sh, t - 0.42, masterAlpha);
      } else {
         // Phase 3: Nostalgic OfficeOS 98 evening clouds splash
         double st = t - 2.25;
         float splashBlend = clamp01((float)(st / 0.32));
         if (splashBlend < 1.0F) {
            drawBiosScreen(g, font, sx, sy, sw, sh, 1.83, masterAlpha * (1.0F - splashBlend));
         }
         drawOfficeOsSplash(g, font, sx, sy, sw, sh, st, masterAlpha * easeOutCubic(splashBlend));
      }

      // Soft CRT glass edge reflection & ultra-gentle 6% scanlines
      g.fillGradient(sx, sy, sx + sw, sy + Math.min(24, sh / 5), argb(masterAlpha * 0.11F, 0xF0F5F8), argb(0.0F, 0xF0F5F8));
      drawScanlines(g, sx, sy, sw, sh, masterAlpha * 0.06F);

      if (t > 0.55) {
         String skipHint = L.t("SPACE / ESC или клик — пропустить");
         int hx = sx + sw - font.width(skipHint) - 8;
         int hy = sy + sh - 13;
         drawTextAlpha(g, font, skipHint, hx, hy, masterAlpha * 0.70F, 0xC6D5DE, false);
      }

      g.pose().popPose();
      RenderSystem.disableBlend();
   }

   private static void renderWorldBoot(GuiGraphics g, Font font, int w, int h, double t, float masterAlpha, String worldTitle) {
      if (masterAlpha <= 0.01F) return;
      RenderSystem.enableBlend();
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, 950.0F);

      int bezel = Math.max(10, Math.min(22, Math.min(w, h) / 22));
      int sx = bezel;
      int sy = bezel;
      int sw = Math.max(140, w - bezel * 2);
      int sh = Math.max(100, h - bezel * 2 - 12);

      drawCrtBezel(g, font, w, h, sx, sy, sw, sh, masterAlpha, t, true);

      // Cozy nostalgic Windows 98 evening-sky clouds desktop
      drawSkyCloudsBackdrop(g, sx, sy, sw, sh, t, masterAlpha);

      int winW = Math.min(346, sw - 24);
      int winH = Math.min(186, sh - 24);
      int wx = sx + (sw - winW) / 2;
      int wy = sy + (sh - winH) / 2;

      drawWin98Window(g, font, wx, wy, winW, winH, L.t("OfficeOS 98 — Подключение к миру"), masterAlpha);

      int cx = wx + 16;
      int cy = wy + 30;
      drawMiniEmblem(g, cx, cy, masterAlpha);

      String head = (worldTitle == null || worldTitle.isBlank()) ? L.t("Загрузка мира…") : worldTitle;
      drawTextAlpha(g, font, trimToWidth(font, head, winW - 64), cx + 40, cy + 3, masterAlpha, 0x1B2430, false);
      drawTextAlpha(g, font, trimToWidth(font, "Signed & Sealed · OfficeOS 98 v" + RealDocs.VERSION, winW - 64), cx + 40, cy + 16, masterAlpha * 0.78F, 0x4E5C6E, false);

      int barX = wx + 15;
      int barY = wy + 69;
      int barW = winW - 30;
      drawWin98ProgressBar(g, barX, barY, barW, 16, -1.0F, t, masterAlpha);

      int termX = wx + 15;
      int termY = wy + 94;
      int termW = winW - 30;
      int termH = winH - 108;
      if (termH >= 36) {
         g.fill(termX - 1, termY - 1, termX + termW + 1, termY + termH + 1, argb(masterAlpha, 0x848078));
         g.fill(termX, termY, termX + termW, termY + termH, argb(masterAlpha, 0x111C21));
         g.fill(termX, termY, termX + termW, termY + 1, argb(masterAlpha, 0x0A1114));
         String[] logs = new String[]{
            "> MOUNT ARCHIVE:/signedsealed.dat ... OK",
            "> SYNC PASSPORTS & BORDER STAMPS ... OK",
            "> CALIBRATE CHECKPOINT BARRIERS ... OK",
            "> INITIALIZE COURIER DRONE LINK ... OK",
            "> PREPARING INSPECTOR DESK ..."
         };
         int visibleLines = Math.min(logs.length, 1 + (int)(t * 1.55));
         int maxRows = Math.max(1, (termH - 8) / 11);
         int startRow = Math.max(0, visibleLines - maxRows);
         int ly = termY + 5;
         for (int i = startRow; i < visibleLines; i++) {
            String line = logs[i];
            if (i == visibleLines - 1 && ((int)(t * 2.8) % 2 == 0)) {
               line = line + " _";
            }
            int col = i == visibleLines - 1 ? 0xECE5CE : 0x8ECBA6;
            drawTextAlpha(g, font, trimToWidth(font, line, termW - 12), termX + 6, ly, masterAlpha * 0.94F, col, false);
            ly += 11;
         }
      }

      drawScanlines(g, sx, sy, sw, sh, masterAlpha * 0.06F);

      g.pose().popPose();
      RenderSystem.disableBlend();
   }

   private static void drawBiosScreen(GuiGraphics g, Font font, int sx, int sy, int sw, int sh, double bt, float alpha) {
      if (alpha <= 0.01F) return;
      // Warm deep slate-navy CRT screen (pleasant warm phosphor feel, zero harsh pitch black)
      g.fillGradient(sx, sy, sx + sw, sy + sh, argb(alpha, 0x121922), argb(alpha, 0x0E151D));

      int lx = sx + 16;
      int ly = sy + 14;
      int maxW = sw - 32;

      if (sw >= 260) {
         int ex = sx + sw - 88;
         int ey = sy + 12;
         g.fill(ex, ey, ex + 72, ey + 28, argb(alpha * 0.14F, 0xE8C872));
         drawOutline(g, ex, ey, 72, 28, argb(alpha * 0.65F, 0xD9B65B));
         drawTextAlpha(g, font, "SEAL BIOS", ex + 10, ey + 5, alpha, 0xF0D27A, false);
         drawTextAlpha(g, font, "REV " + RealDocs.VERSION, ex + 10, ey + 16, alpha * 0.84F, 0x9ED6B5, false);
      }

      drawTextAlpha(g, font, trimToWidth(font, "REALDOCS BIOS v" + RealDocs.VERSION + "  (C) 1998 Ministry of Border Control", maxW - 84), lx, ly, alpha, 0xEFE8D4, false);
      drawTextAlpha(g, font, trimToWidth(font, "Signed & Sealed Checkpoint Terminal — POST Diagnostics", maxW - 84), lx, ly + 12, alpha * 0.82F, 0x98B8C6, false);
      g.fill(lx, ly + 24, sx + sw - 16, ly + 25, argb(alpha * 0.25F, 0x8CAAB8));
      ly += 32;

      float memP = clamp01((float)(bt / 0.72));
      int memKb = (int)(65536 * easeOutCubic(memP));
      String memStr = "Memory Test : " + memKb + "K" + (memP >= 0.99F ? " OK" : "");
      drawTextAlpha(g, font, "CPU : BLOCKIUM-II 333 MHz  ... OK", lx, ly, alpha, 0xE6DFCC, false);
      ly += 12;
      if (bt > 0.10) {
         drawTextAlpha(g, font, memStr, lx, ly, alpha, 0xE6DFCC, false);
         ly += 16;
      }

      String[] postLines = new String[]{
         "Primary Master   : ARCHIVE-HDD 2.6GB   [MOUNTED]",
         "Crypto Module    : HMAC-SHA256 SEAL    [VERIFIED]",
         "Border Devices   : DESK + BARRIER GATE [ONLINE]",
         "Courier Uplink   : QUAD-DRONE RELAY    [READY]",
         "Passport Control : ENTRY / EXIT / DENY [LOADED]",
         "",
         "Starting OfficeOS 98..."
      };
      double[] times = new double[]{0.34, 0.56, 0.80, 1.02, 1.24, 1.38, 1.46};
      int lastShown = -1;
      for (int i = 0; i < postLines.length; i++) {
         if (bt >= times[i]) {
            lastShown = i;
            if (!postLines[i].isEmpty() && ly < sy + sh - 24) {
               int col = i == postLines.length - 1 ? 0xF0D27A : 0xA6D8BA;
               String txt = postLines[i];
               if (i == postLines.length - 1 && ((int)(bt * 4.0) % 2 == 0)) {
                  txt = txt + " _";
               }
               drawTextAlpha(g, font, trimToWidth(font, txt, maxW), lx, ly, alpha, col, false);
            }
            ly += 12;
         }
      }

      if (lastShown >= 0) {
         drawTextAlpha(g, font, trimToWidth(font, "F2: Archive Setup   DEL: Registry BIOS", maxW), lx, sy + sh - 13, alpha * 0.56F, 0x8AA6B4, false);
      }
   }

   private static void drawOfficeOsSplash(GuiGraphics g, Font font, int sx, int sy, int sw, int sh, double st, float alpha) {
      if (alpha <= 0.01F) return;
      drawSkyCloudsBackdrop(g, sx, sy, sw, sh, st, alpha);

      int cardW = Math.min(324, sw - 28);
      int cardH = Math.min(152, sh - 28);
      int cx = sx + (sw - cardW) / 2;
      int cy = sy + (sh - cardH) / 2;

      drawWin98Window(g, font, cx, cy, cardW, cardH, "OfficeOS 98 · Signed & Sealed", alpha);

      int ix = cx + 18;
      int iy = cy + 32;
      drawMiniEmblem(g, ix, iy, alpha);

      drawTextAlpha(g, font, "SIGNED & SEALED", ix + 40, iy + 2, alpha, 0x1A293D, false);
      drawTextAlpha(g, font, "OfficeOS 98 · Build " + RealDocs.VERSION, ix + 40, iy + 14, alpha * 0.85F, 0x465B73, false);
      drawTextAlpha(g, font, trimToWidth(font, L.t("Документы · КПП · Почта"), cardW - 68), ix + 40, iy + 25, alpha * 0.74F, 0x617080, false);

      float prog = easeInOutCubic(clamp01((float)(st / 1.50)));
      int bx = cx + 16;
      int by = cy + cardH - 46;
      int bw = cardW - 32;
      drawWin98ProgressBar(g, bx, by, bw, 16, prog, st, alpha);

      String stage;
      if (prog < 0.30F) {
         stage = L.t("Загрузка реестра паспортов…");
      } else if (prog < 0.62F) {
         stage = L.t("Калибровка печатей и КПП…");
      } else if (prog < 0.92F) {
         stage = L.t("Запуск OfficeOS 98…");
      } else {
         stage = L.t("Система готова!");
      }
      int pct = Math.min(100, Math.round(prog * 100.0F));
      drawTextAlpha(g, font, trimToWidth(font, stage, bw - 36), bx, by + 22, alpha * 0.90F, 0x242E38, false);
      String pctStr = pct + "%";
      drawTextAlpha(g, font, pctStr, bx + bw - font.width(pctStr), by + 22, alpha * 0.88F, 0x24558A, false);
   }

   /** Cozy late-90s Windows 98 inspired sky-teal gradient with soft drifting pastel clouds. */
   public static void drawSkyCloudsBackdrop(GuiGraphics g, int sx, int sy, int sw, int sh, double t, float alpha) {
      int midY = sy + (int)(sh * 0.56F);
      g.fillGradient(sx, sy, sx + sw, midY, argb(alpha, 0x173C54), argb(alpha, 0x2A637D));
      g.fillGradient(sx, midY, sx + sw, sy + sh, argb(alpha, 0x2A637D), argb(alpha, 0x18394C));

      // Warm subtle sunset-horizon band near the bottom
      int horizTop = sy + (int)(sh * 0.72F);
      g.fillGradient(sx, horizTop, sx + sw, sy + sh, argb(0.0F, 0xD8A86C), argb(alpha * 0.14F, 0xD8A86C));

      int[] baseX = {18, 124, 248, 376, 496};
      int[] baseY = {24, 52, 34, 68, 42};
      int[] widths = {72, 94, 80, 104, 66};
      int cloudCol = argb(alpha * 0.14F, 0xDCEEF6);
      int hiCol = argb(alpha * 0.10F, 0xF5F8FA);
      int span = sw + 140;
      for (int i = 0; i < baseX.length; i++) {
         int drift = (int)((t * (4.0 + (i % 3) * 1.8)) % span);
         int cx = sx - 110 + ((baseX[i] + drift) % span);
         int cy = sy + baseY[i];
         if (cy + 16 >= sy + sh) continue;
         int cw = widths[i];
         drawClampedRect(g, sx, sy, sw, sh, cx, cy + 6, cw, 9, cloudCol);
         drawClampedRect(g, sx, sy, sw, sh, cx + cw / 6, cy + 2, cw * 2 / 3, 6, cloudCol);
         drawClampedRect(g, sx, sy, sw, sh, cx + cw / 3, cy, cw / 3, 4, hiCol);
      }
   }

   private static void drawClampedRect(GuiGraphics g, int sx, int sy, int sw, int sh, int x, int y, int w, int h, int col) {
      int x0 = Math.max(sx, x);
      int y0 = Math.max(sy, y);
      int x1 = Math.min(sx + sw, x + w);
      int y1 = Math.min(sy + sh, y + h);
      if (x1 > x0 && y1 > y0) {
         g.fill(x0, y0, x1, y1, col);
      }
   }

   private static void drawCrtBezel(GuiGraphics g, Font font, int w, int h, int sx, int sy, int sw, int sh, float alpha, double t, boolean hddActive) {
      g.fillGradient(0, 0, w, sy, argb(alpha, 0xD2CBB9), argb(alpha, 0xCBC3B1));
      g.fillGradient(0, sy + sh, w, h, argb(alpha, 0xC4BCAA), argb(alpha, 0xBDB5A3));
      g.fillGradient(0, sy, sx, sy + sh, argb(alpha, 0xCFC7B5), argb(alpha, 0xC1B9A7));
      g.fillGradient(sx + sw, sy, w, sy + sh, argb(alpha, 0xC9C1AF), argb(alpha, 0xBAB2A0));

      g.fill(0, 0, w, 2, argb(alpha, 0xE7E2D5));
      g.fill(0, 0, 2, h, argb(alpha, 0xDFD9CA));
      g.fill(0, h - 2, w, h, argb(alpha, 0x8A8374));
      g.fill(w - 2, 0, w, h, argb(alpha, 0x8A8374));

      drawOutline(g, sx - 4, sy - 4, sw + 8, sh + 8, argb(alpha, 0xA29B8B));
      drawOutline(g, sx - 3, sy - 3, sw + 6, sh + 6, argb(alpha, 0x736D60));
      drawOutline(g, sx - 2, sy - 2, sw + 4, sh + 4, argb(alpha, 0x3A3730));
      drawOutline(g, sx - 1, sy - 1, sw + 2, sh + 2, argb(alpha, 0x1D2024));

      int botY = sy + sh + 4;
      int botH = h - (sy + sh);
      if (botH >= 12) {
         String brand = "REALDOCS CRT-98";
         int bx = w / 2 - font.width(brand) / 2;
         int ty = botY + (botH - 12) / 2;
         drawTextAlpha(g, font, brand, bx, ty + 1, alpha * 0.42F, 0xECE6D8, false);
         drawTextAlpha(g, font, brand, bx, ty, alpha * 0.78F, 0x5B554A, false);

         int ledY = botY + (botH - 8) / 2;
         int pwrX = sx + sw - 12;
         g.fill(pwrX - 1, ledY - 1, pwrX + 6, ledY + 5, argb(alpha, 0x625C50));
         g.fill(pwrX, ledY, pwrX + 5, ledY + 4, argb(alpha, 0x4ED17E));
         g.fill(pwrX + 1, ledY + 1, pwrX + 3, ledY + 2, argb(alpha, 0xC6FAD8));

         int hddX = pwrX - 13;
         boolean blink = hddActive && (((int)(t * 6.5) + (int)(t * 2.9)) % 2 == 0);
         g.fill(hddX - 1, ledY - 1, hddX + 6, ledY + 5, argb(alpha, 0x625C50));
         g.fill(hddX, ledY, hddX + 5, ledY + 4, argb(alpha, blink ? 0xE6A949 : 0x765C33));
      }
   }

   public static void drawWin98Window(GuiGraphics g, Font font, int x, int y, int w, int h, String title, float alpha) {
      g.fill(x + 4, y + 4, x + w + 4, y + h + 4, argb(alpha * 0.28F, 0x061018));
      g.fill(x, y, x + w, y + h, argb(alpha, 0xDBD7CE));
      g.fill(x, y, x + w, y + 1, argb(alpha, 0xF7F5F0));
      g.fill(x, y, x + 1, y + h, argb(alpha, 0xF7F5F0));
      g.fill(x + 1, y + 1, x + w - 1, y + 2, argb(alpha, 0xECE8E0));
      g.fill(x, y + h - 1, x + w, y + h, argb(alpha, 0x4E4C47));
      g.fill(x + w - 1, y, x + w, y + h, argb(alpha, 0x4E4C47));
      g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, argb(alpha, 0x8F8B82));
      g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, argb(alpha, 0x8F8B82));

      int tx = x + 3;
      int ty = y + 3;
      int tw = w - 6;
      int th = 17;
      g.fillGradient(tx, ty, tx + tw, ty + th, argb(alpha, 0x1D4273), argb(alpha, 0x4679A3));
      drawTextAlpha(g, font, trimToWidth(font, title, tw - 44), tx + 6, ty + 5, alpha, 0xF8F7F2, false);

      for (int i = 0; i < 3; i++) {
         int bx = tx + tw - 14 - i * 13;
         int by = ty + 3;
         g.fill(bx, by, bx + 11, by + 11, argb(alpha, 0xDBD7CE));
         g.fill(bx, by, bx + 11, by + 1, argb(alpha, 0xF8F7F2));
         g.fill(bx, by + 10, bx + 11, by + 11, argb(alpha, 0x52504B));
         g.fill(bx + 10, by, bx + 11, by + 11, argb(alpha, 0x52504B));
      }
   }

   private static void drawWin98ProgressBar(GuiGraphics g, int x, int y, int w, int h, float progress, double t, float alpha) {
      g.fill(x, y, x + w, y + h, argb(alpha, 0xF5F3EE));
      g.fill(x, y, x + w - 1, y + 1, argb(alpha, 0x8A867E));
      g.fill(x, y, x + 1, y + h - 1, argb(alpha, 0x8A867E));
      g.fill(x + 1, y + 1, x + w - 1, y + h - 1, argb(alpha, 0xECE9E2));

      int ix = x + 3;
      int iy = y + 3;
      int iw = w - 6;
      int ih = h - 6;
      int segW = 9;
      int gap = 2;
      int step = segW + gap;

      if (progress >= 0.0F) {
         int fillW = (int)(iw * clamp01(progress));
         for (int px = 0; px + 3 < fillW; px += step) {
            int sw = Math.min(segW, fillW - px);
            g.fill(ix + px, iy, ix + px + sw, iy + ih, argb(alpha, 0x265F99));
            g.fill(ix + px, iy, ix + px + sw, iy + 2, argb(alpha, 0x5A95CC));
         }
      } else {
         int trainW = step * 5;
         float cycle = (float)((t * 0.58) % 1.0);
         int startX = -trainW + (int)((iw + trainW) * cycle);
         for (int k = 0; k < 5; k++) {
            int sx0 = Math.max(0, startX + k * step);
            int sx1 = Math.min(iw, startX + k * step + segW);
            if (sx1 > sx0) {
               g.fill(ix + sx0, iy, ix + sx1, iy + ih, argb(alpha, 0x265F99));
               g.fill(ix + sx0, iy, ix + sx1, iy + 2, argb(alpha, 0x5A95CC));
            }
         }
      }
   }

   private static void drawMiniEmblem(GuiGraphics g, int x, int y, float alpha) {
      g.fill(x + 1, y + 1, x + 33, y + 33, argb(alpha * 0.25F, 0x000000));
      RenderSystem.enableBlend();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, clamp01(alpha));
      g.blit(TitleThemeHandler.MOD_LOGO, x, y, 32, 32, 0.0F, 0.0F, 512, 512, 512, 512);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      drawOutline(g, x, y, 32, 32, argb(alpha, 0x9C8454));
   }

   private static void drawScanlines(GuiGraphics g, int x, int y, int w, int h, float alpha) {
      int col = argb(alpha, 0x061017);
      if ((col >>> 24) < 3) return;
      for (int yy = y; yy < y + h; yy += 3) {
         g.fill(x, yy, x + w, yy + 1, col);
      }
   }

   private static void drawOutline(GuiGraphics g, int x, int y, int w, int h, int col) {
      g.fill(x, y, x + w, y + 1, col);
      g.fill(x, y + h - 1, x + w, y + h, col);
      g.fill(x, y, x + 1, y + h, col);
      g.fill(x + w - 1, y, x + w, y + h, col);
   }

   private static void drawTextAlpha(GuiGraphics g, Font font, String text, int x, int y, float alpha, int rgb, boolean shadow) {
      int a = Math.round(clamp01(alpha) * 255.0F);
      if (a < 8 || text == null || text.isEmpty()) return;
      g.drawString(font, text, x, y, (a << 24) | (rgb & 0xFFFFFF), shadow);
   }

   private static String trimToWidth(Font font, String s, int maxW) {
      if (s == null || maxW <= 8) return "";
      if (font.width(s) <= maxW) return s;
      String ell = "…";
      int target = maxW - font.width(ell);
      int cut = s.length();
      while (cut > 0 && font.width(s.substring(0, cut)) > target) {
         cut--;
      }
      return cut <= 0 ? "" : s.substring(0, cut) + ell;
   }

   private static void playSoftSound(net.minecraft.sounds.SoundEvent ev, float vol, float pitch) {
      try {
         Minecraft mc = Minecraft.getInstance();
         if (mc.getSoundManager() != null && ev != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ev, pitch, vol));
         }
      } catch (Throwable ignored) {
      }
   }

   private static int argb(float alpha, int rgb) {
      int a = Math.round(clamp01(alpha) * 255.0F);
      return (a << 24) | (rgb & 0xFFFFFF);
   }

   private static float clamp01(float v) {
      return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
   }

   private static float easeOutCubic(float t) {
      float u = 1.0F - clamp01(t);
      return 1.0F - u * u * u;
   }

   private static float easeInOutCubic(float t) {
      float x = clamp01(t);
      return x < 0.5F ? 4.0F * x * x * x : 1.0F - (float)Math.pow(-2.0 * x + 2.0, 3.0) / 2.0F;
   }

   private static float easeOutExpo(float t) {
      float x = clamp01(t);
      return x >= 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0, -10.0 * x);
   }
}
