package ru.realdocs.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.minecraftforge.fml.loading.progress.ProgressMeter;
import net.minecraftforge.fml.loading.progress.StartupNotificationManager;
import org.joml.Matrix4f;
import ru.realdocs.RealDocs;

/**
 * Optional nostalgic 1998 CRT workstation startup screen ("OfficeOS 98 / REALDOCS BIOS").
 * Only activates when {@link ClientConfig#retroLoadingScreen} is enabled by the player.
 * Uses untextured quads + a crisp embedded 5x7 bitmap font so it renders smoothly from frame 0
 * with a warm, eye-friendly dusk-sky clouds palette, live JVM memory gauge, and real Forge progress.
 */
public final class RetroLoadingOverlay extends Overlay {
   private final Overlay delegate;
   private final long startNs;
   private long lastNs;
   private float smoothProg = 0.0F;
   private boolean markedIntroDone = false;

   private final Field reloadField;
   private final Field progressField;
   private final Field fadeOutField;

   public RetroLoadingOverlay(Overlay delegate) {
      this.delegate = delegate;
      this.startNs = System.nanoTime();
      this.lastNs = this.startNs;
      this.reloadField = findField(delegate.getClass(), ReloadInstance.class, "reload", "f_96161_");
      this.progressField = findField(delegate.getClass(), float.class, "currentProgress", "f_96165_");
      this.fadeOutField = findField(delegate.getClass(), long.class, "fadeOutStart", "f_96166_");
   }

   /** Called as early as possible during client mod construction (only when opted-in). */
   public static void installEarly() {
      if (!ClientConfig.retroLoadingScreen) {
         return;
      }
      try {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null) {
            mc.execute(RetroLoadingOverlay::tryWrap);
         }
      } catch (Throwable ignored) {
      }
   }

   /** Wraps any active vanilla/Forge LoadingOverlay on the render thread when enabled. */
   public static void tryWrap() {
      if (!ClientConfig.retroLoadingScreen) {
         return;
      }
      try {
         Minecraft mc = Minecraft.getInstance();
         if (mc == null) return;
         Overlay cur = mc.getOverlay();
         if (cur instanceof LoadingOverlay && !(cur instanceof RetroLoadingOverlay)) {
            mc.setOverlay(new RetroLoadingOverlay(cur));
         }
      } catch (Throwable ignored) {
      }
   }

   @Override
   public boolean isPauseScreen() {
      return this.delegate.isPauseScreen();
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      Minecraft mc = Minecraft.getInstance();
      long now = System.nanoTime();
      double dt = Math.min(0.1, (now - this.lastNs) / 1_000_000_000.0);
      this.lastNs = now;
      double elapsed = (now - this.startNs) / 1_000_000_000.0;

      // 1) Save GUI matrices before ForgeLoadingOverlay modifies them
      g.flush();
      Matrix4f savedProj = new Matrix4f(RenderSystem.getProjectionMatrix());
      VertexSorting savedSort = RenderSystem.getVertexSorting();
      Matrix4f savedMV = new Matrix4f(RenderSystem.getModelViewMatrix());

      // 2) Advance real vanilla/Forge loading logic
      this.delegate.render(g, mx, my, pt);

      // 3) Restore GUI matrices cleanly
      RenderSystem.setProjectionMatrix(savedProj, savedSort);
      RenderSystem.applyModelViewMatrix();
      RenderSystem.getModelViewMatrix().set(savedMV);

      if (mc.getOverlay() == null) {
         RetroBootOverlay.markIntroDoneByLoader();
         return;
      }

      // 4) Smooth real reload progress & fade-out window
      float rawProg = readProgress();
      if (rawProg > this.smoothProg) {
         this.smoothProg += (rawProg - this.smoothProg) * (float)(1.0 - Math.exp(-dt * 9.0));
      } else if (rawProg >= 0.999F) {
         this.smoothProg = 1.0F;
      }
      this.smoothProg = Mth.clamp(this.smoothProg, 0.0F, 1.0F);

      long fadeStart = readFadeOutStart();
      float fade = 1.0F;
      boolean fadingToTitle = false;
      if (fadeStart > -1L) {
         float fadeTimer = (float)(Util.getMillis() - fadeStart) / 1000.0F;
         if (fadeTimer >= 1.0F) {
            fade = 1.0F - Mth.clamp(fadeTimer - 1.0F, 0.0F, 1.0F);
            fadingToTitle = true;
         } else {
            this.smoothProg = 1.0F;
         }
         if (!this.markedIntroDone) {
            this.markedIntroDone = true;
            RetroBootOverlay.markIntroDoneByLoader();
         }
      }

      int w = mc.getWindow().getGuiScaledWidth();
      int h = mc.getWindow().getGuiScaledHeight();

      // 5) Render destination screen underneath during fade-out (respecting customTitleScreen config!)
      if (fadingToTitle && mc.screen != null) {
         if (ClientConfig.customTitleScreen && mc.screen.getClass() == TitleScreen.class) {
            TitleThemeHandler.renderTitleWithoutBoot(mc.screen, g, mx, my, pt);
         } else {
            mc.screen.render(g, mx, my, pt);
         }
      }

      float alpha = fadingToTitle ? easeInOutCubic(fade) : 1.0F;
      if (alpha > 0.01F) {
         renderRetroComputer(g, w, h, elapsed, this.smoothProg, alpha, fadeStart > -1L);
      }
      g.flush();
   }

   private void renderRetroComputer(GuiGraphics g, int w, int h, double t, float prog, float alpha, boolean ready) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, 900.0F);

      int bezel = Math.max(10, Math.min(20, Math.min(w, h) / 24));
      int sx = bezel;
      int sy = bezel;
      int sw = Math.max(160, w - bezel * 2);
      int sh = Math.max(120, h - bezel * 2 - 12);

      // Warm vintage sunlit-beige 1998 CRT monitor casing
      drawBezel(g, w, h, sx, sy, sw, sh, alpha, t, !ready);

      // Cozy nostalgic Windows 98 evening sky-teal gradient backdrop
      int midY = sy + (int)(sh * 0.56F);
      g.fillGradient(sx, sy, sx + sw, midY, argb(alpha, 0x163950), argb(alpha, 0x295F78));
      g.fillGradient(sx, midY, sx + sw, sy + sh, argb(alpha, 0x295F78), argb(alpha, 0x18384A));

      // Gentle drifting Win98-inspired pastel pixel clouds
      drawSoftClouds(g, sx, sy, sw, sh, t, alpha);

      // Soft warm glass reflection strip along top edge + subtle corner vignette
      g.fillGradient(sx, sy, sx + sw, sy + Math.min(28, sh / 5), argb(alpha * 0.14F, 0xE8F4FA), argb(0.0F, 0xE8F4FA));
      g.fillGradient(sx, sy + sh - Math.min(26, sh / 5), sx + sw, sy + sh, argb(0.0F, 0x091620), argb(alpha * 0.30F, 0x091620));

      // === TOP BIOS TELEMETRY STRIP (calm warm ivory & soft amber) ===
      int topY = sy + 7;
      int leftX = sx + 12;
      g.fill(sx, sy, sx + sw, sy + 24, argb(alpha * 0.32F, 0x0B1E2B));
      g.fill(sx, sy + 24, sx + sw, sy + 25, argb(alpha * 0.35F, 0x7EB8CC));
      drawBmpText(g, "REALDOCS BIOS v" + RealDocs.VERSION + "  //  SIGNED & SEALED", leftX, topY + 2, 1, argb(alpha * 0.95F, 0xEDE5CE));

      Runtime rt = Runtime.getRuntime();
      long maxMb = Math.max(1L, rt.maxMemory() / (1024L * 1024L));
      long usedMb = Math.max(0L, (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L));
      float memFrac = Mth.clamp((float)usedMb / (float)maxMb, 0.0F, 1.0F);
      String memTxt = "RAM " + usedMb + "/" + maxMb + "MB";
      int memW = bmpWidth(memTxt, 1);
      int memX = sx + sw - memW - 12;
      if (memX > leftX + 225) {
         drawBmpText(g, memTxt, memX, topY, 1, argb(alpha * 0.90F, 0xE8CE86));
         int mbW = Math.min(116, memW);
         int mbX = sx + sw - mbW - 12;
         int mbY = topY + 9;
         g.fill(mbX, mbY, mbX + mbW, mbY + 4, argb(alpha * 0.70F, 0x0D1E26));
         int filled = Math.max(2, (int)(mbW * memFrac));
         int ramCol = memFrac > 0.85F ? 0xD96C6C : (memFrac > 0.65F ? 0xE6B95C : 0x7ED19C);
         g.fill(mbX, mbY, mbX + filled, mbY + 4, argb(alpha * 0.92F, ramCol));
      }

      // === CENTERED CLASSIC WIN98 LINEN-GRAY DIALOG ===
      int winW = Math.min(356, sw - 24);
      int winH = Math.min(198, sh - 44);
      int wx = sx + (sw - winW) / 2;
      int wy = sy + 28 + Math.max(0, (sh - 34 - winH) / 2);

      drawWin98Window(g, wx, wy, winW, winH, "OFFICEOS 98  -  SYSTEM STARTUP", alpha);

      int ex = wx + 15;
      int ey = wy + 28;
      drawPassportSealIcon(g, ex, ey, alpha);

      drawBmpText(g, "SIGNED & SEALED", ex + 40, ey + 2, 2, argb(alpha, 0x1B2B40));
      drawBmpText(g, "OFFICEOS 98  EDITION " + RealDocs.VERSION, ex + 40, ey + 20, 1, argb(alpha * 0.82F, 0x4A5B6E));

      String stageTxt = ready ? "SYSTEM READY - OPENING MENU..." : pickStageText(prog);
      int pct = Math.min(100, Math.round(prog * 100.0F));
      int barX = wx + 15;
      int barY = wy + 69;
      int barW = winW - 30;
      drawBmpText(g, trimBmp(stageTxt, barW - 34, 1), barX, barY - 10, 1, argb(alpha, 0x25303B));
      String pctStr = pct + "%";
      drawBmpText(g, pctStr, barX + barW - bmpWidth(pctStr, 1), barY - 10, 1, argb(alpha, 0x24558A));

      drawWin98Progress(g, barX, barY, barW, 15, prog, t, alpha);

      // Calm slate-teal console with warm soft-mint typography (zero harsh glare)
      int termX = wx + 15;
      int termY = wy + 92;
      int termW = winW - 30;
      int termH = winH - 105;
      if (termH >= 32) {
         g.fill(termX - 1, termY - 1, termX + termW + 1, termY + termH + 1, argb(alpha, 0x848078));
         g.fill(termX, termY, termX + termW, termY + termH, argb(alpha, 0x111C21));
         g.fill(termX, termY, termX + termW, termY + 1, argb(alpha, 0x0A1114));

         List<String> lines = collectLiveLines(prog, ready);
         int maxRows = Math.max(1, (termH - 8) / 10);
         int startRow = Math.max(0, lines.size() - maxRows);
         int ly = termY + 5;
         for (int i = startRow; i < lines.size(); i++) {
            String ln = lines.get(i);
            boolean isLast = i == lines.size() - 1;
            if (isLast && ((int)(t * 3.0) % 2 == 0)) {
               ln = ln + " _";
            }
            int col = isLast ? 0xE6DFC8 : 0x8CCBA6;
            drawBmpText(g, trimBmp(ln, termW - 10, 1), termX + 6, ly, 1, argb(alpha * 0.94F, col));
            ly += 10;
         }
      }

      // Ultra-subtle CRT scanlines (6% alpha — nostalgic texture, completely comfortable on the eyes)
      int scanCol = argb(alpha * 0.06F, 0x061017);
      if ((scanCol >>> 24) >= 3) {
         for (int yy = sy; yy < sy + sh; yy += 3) {
            g.fill(sx, yy, sx + sw, yy + 1, scanCol);
         }
      }

      // Gentle warm ivory CRT power-on glow during first 0.30s
      if (t < 0.30 && !ready) {
         float flash = (1.0F - (float)(t / 0.30)) * 0.30F * alpha;
         g.fill(sx, sy, sx + sw, sy + sh, argb(flash, 0xF5EFE0));
      }

      g.pose().popPose();
      RenderSystem.disableBlend();
   }

   private static void drawSoftClouds(GuiGraphics g, int sx, int sy, int sw, int sh, double t, float alpha) {
      int[] baseX = {22, 130, 260, 390, 520};
      int[] baseY = {38, 62, 44, 74, 50};
      int[] widths = {74, 96, 82, 108, 68};
      int cloudCol = argb(alpha * 0.13F, 0xD8ECF5);
      int hiCol = argb(alpha * 0.10F, 0xF2F7FA);
      int span = sw + 140;
      for (int i = 0; i < baseX.length; i++) {
         int drift = (int)((t * (4.5 + (i % 3) * 2.0)) % span);
         int cx = sx - 110 + ((baseX[i] + drift) % span);
         int cy = sy + baseY[i];
         if (cy + 18 >= sy + sh) continue;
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

   private static String pickStageText(float p) {
      if (p < 0.20F) return "BIOS POST & MOD INIT...";
      if (p < 0.45F) return "LOADING ASSETS & ARCHIVES...";
      if (p < 0.72F) return "BAKING MODELS & STAMPS...";
      if (p < 0.94F) return "MOUNTING OFFICEOS 98...";
      return "FINALIZING WORKSTATION...";
   }

   private static List<String> collectLiveLines(float prog, boolean ready) {
      List<String> out = new ArrayList<>();
      out.add("> REALDOCS BIOS POST ... OK");
      out.add("> SEAL HMAC-SHA256 MODULE ... OK");
      try {
         List<ProgressMeter> meters = StartupNotificationManager.getCurrentProgress();
         for (ProgressMeter pm : meters) {
            String name = pm.name() == null ? "" : pm.name().trim();
            String lbl = (pm.label() != null && pm.label().getText() != null) ? pm.label().getText().trim() : "";
            int pct = Math.min(100, Math.max(0, Math.round(pm.progress() * 100.0F)));
            String entry = "> [" + String.format(java.util.Locale.ROOT, "%3d", pct) + "%] " + (lbl.isEmpty() ? name : lbl);
            out.add(entry.toUpperCase(java.util.Locale.ROOT));
         }
      } catch (Throwable ignored) {
      }
      if (out.size() <= 2) {
         if (prog >= 0.25F) out.add("> PASSPORT & VISA REGISTRY ... LOADED");
         if (prog >= 0.55F) out.add("> CHECKPOINT & DRONE BUS ... ONLINE");
         if (prog >= 0.80F) out.add("> OFFICEOS 98 DESKTOP ... READY");
      }
      if (ready) {
         out.add("> BOOT COMPLETE - WELCOME INSPECTOR");
      }
      return out;
   }

   private void drawBezel(GuiGraphics g, int w, int h, int sx, int sy, int sw, int sh, float alpha, double t, boolean hddActive) {
      // Warm sunlit vintage computer plastic casing
      int topTone = argb(alpha, 0xD2CBB9);
      int botTone = argb(alpha, 0xBDB5A3);
      g.fillGradient(0, 0, w, sy, topTone, argb(alpha, 0xCBC3B1));
      g.fillGradient(0, sy + sh, w, h, argb(alpha, 0xC4BCAA), botTone);
      g.fillGradient(0, sy, sx, sy + sh, argb(alpha, 0xCFC7B5), argb(alpha, 0xC1B9A7));
      g.fillGradient(sx + sw, sy, w, sy + sh, argb(alpha, 0xC9C1AF), argb(alpha, 0xBAB2A0));

      // Subtle molded plastic edge bevel
      g.fill(0, 0, w, 2, argb(alpha, 0xE7E2D5));
      g.fill(0, 0, 2, h, argb(alpha, 0xDFD9CA));
      g.fill(0, h - 2, w, h, argb(alpha, 0x8A8374));
      g.fill(w - 2, 0, w, h, argb(alpha, 0x8A8374));

      // Recessed CRT monitor frame lip
      drawOutline(g, sx - 4, sy - 4, sw + 8, sh + 8, argb(alpha, 0xA29B8B));
      drawOutline(g, sx - 3, sy - 3, sw + 6, sh + 6, argb(alpha, 0x736D60));
      drawOutline(g, sx - 2, sy - 2, sw + 4, sh + 4, argb(alpha, 0x3A3730));
      drawOutline(g, sx - 1, sy - 1, sw + 2, sh + 2, argb(alpha, 0x1D2024));

      int botH = h - (sy + sh);
      if (botH >= 12) {
         int midY = sy + sh + (botH - 7) / 2;
         String brand = "REALDOCS CRT-98";
         int bx = w / 2 - bmpWidth(brand, 1) / 2;
         drawBmpText(g, brand, bx, midY + 1, 1, argb(alpha * 0.40F, 0xEAE4D6));
         drawBmpText(g, brand, bx, midY, 1, argb(alpha * 0.78F, 0x5E584C));

         int ledY = sy + sh + (botH - 5) / 2;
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

   private static void drawWin98Window(GuiGraphics g, int x, int y, int w, int h, String title, float alpha) {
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
      int th = 16;
      g.fillGradient(tx, ty, tx + tw, ty + th, argb(alpha, 0x1D4273), argb(alpha, 0x4679A3));
      drawBmpText(g, trimBmp(title, tw - 44, 1), tx + 6, ty + 5, 1, argb(alpha, 0xF8F7F2));

      for (int i = 0; i < 3; i++) {
         int bx = tx + tw - 14 - i * 13;
         int by = ty + 3;
         g.fill(bx, by, bx + 11, by + 10, argb(alpha, 0xDBD7CE));
         g.fill(bx, by, bx + 11, by + 1, argb(alpha, 0xF8F7F2));
         g.fill(bx, by + 9, bx + 11, by + 10, argb(alpha, 0x52504B));
         g.fill(bx + 10, by, bx + 11, by + 10, argb(alpha, 0x52504B));
      }
   }

   private static void drawWin98Progress(GuiGraphics g, int x, int y, int w, int h, float progress, double t, float alpha) {
      g.fill(x, y, x + w, y + h, argb(alpha, 0xF5F3EE));
      g.fill(x, y, x + w - 1, y + 1, argb(alpha, 0x8A867E));
      g.fill(x, y, x + 1, y + h - 1, argb(alpha, 0x8A867E));
      g.fill(x + 1, y + 1, x + w - 1, y + h - 1, argb(alpha, 0xECE9E2));

      int ix = x + 3;
      int iy = y + 3;
      int iw = w - 6;
      int ih = h - 6;
      int segW = 8;
      int step = 10;

      int fillW = Math.max(progress > 0.01F ? 8 : 0, (int)(iw * Mth.clamp(progress, 0.0F, 1.0F)));
      for (int px = 0; px + 2 < fillW; px += step) {
         int sw = Math.min(segW, fillW - px);
         g.fill(ix + px, iy, ix + px + sw, iy + ih, argb(alpha, 0x265F99));
         g.fill(ix + px, iy, ix + px + sw, iy + 2, argb(alpha, 0x5A95CC));
      }
      if (progress < 0.99F) {
         int rem = Math.max(0, iw - fillW);
         if (rem > 14) {
            int pulseX = fillW + (int)((rem - 10) * ((t * 0.65) % 1.0));
            g.fill(ix + pulseX, iy, ix + Math.min(iw, pulseX + 8), iy + ih, argb(alpha * 0.30F, 0x5A95CC));
         }
      }
   }

   private static void drawPassportSealIcon(GuiGraphics g, int x, int y, float alpha) {
      g.fill(x + 1, y + 1, x + 28, y + 33, argb(alpha * 0.25F, 0x000000));
      g.fill(x, y, x + 26, y + 32, argb(alpha, 0x6F232B));
      drawOutline(g, x, y, 26, 32, argb(alpha, 0xC9A554));
      g.fill(x + 6, y + 6, x + 20, y + 8, argb(alpha, 0xE5C672));
      g.fill(x + 9, y + 12, x + 17, y + 20, argb(alpha, 0xE5C672));
      g.fill(x + 11, y + 14, x + 15, y + 18, argb(alpha, 0x6F232B));
      g.fill(x + 6, y + 24, x + 20, y + 26, argb(alpha, 0xE5C672));
      g.fill(x + 18, y + 19, x + 31, y + 32, argb(alpha, 0xAC2930));
      g.fill(x + 20, y + 21, x + 29, y + 30, argb(alpha, 0xCF444B));
      g.fill(x + 22, y + 23, x + 27, y + 28, argb(alpha, 0xF0D278));
   }

   private float readProgress() {
      try {
         if (this.reloadField != null) {
            Object r = this.reloadField.get(this.delegate);
            if (r instanceof ReloadInstance ri) {
               return ri.getActualProgress();
            }
         }
         if (this.progressField != null) {
            return this.progressField.getFloat(this.delegate);
         }
      } catch (Throwable ignored) {
      }
      return this.smoothProg;
   }

   private long readFadeOutStart() {
      try {
         if (this.fadeOutField != null) {
            return this.fadeOutField.getLong(this.delegate);
         }
      } catch (Throwable ignored) {
      }
      return -1L;
   }

   private static Field findField(Class<?> cls, Class<?> type, String... names) {
      for (Class<?> c = cls; c != null && c != Object.class; c = c.getSuperclass()) {
         for (String n : names) {
            try {
               Field f = c.getDeclaredField(n);
               if (type.isAssignableFrom(f.getType())) {
                  f.setAccessible(true);
                  return f;
               }
            } catch (Throwable ignored) {
            }
         }
      }
      for (Class<?> c = cls; c != null && c != Object.class; c = c.getSuperclass()) {
         for (Field f : c.getDeclaredFields()) {
            if (type.isAssignableFrom(f.getType())) {
               try {
                  f.setAccessible(true);
                  return f;
               } catch (Throwable ignored) {
               }
            }
         }
      }
      return null;
   }

   private static void drawOutline(GuiGraphics g, int x, int y, int w, int h, int col) {
      g.fill(x, y, x + w, y + 1, col);
      g.fill(x, y + h - 1, x + w, y + h, col);
      g.fill(x, y, x + 1, y + h, col);
      g.fill(x + w - 1, y, x + w, y + h, col);
   }

   private static int argb(float alpha, int rgb) {
      int a = Math.round(Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F);
      return (a << 24) | (rgb & 0xFFFFFF);
   }

   private static float easeInOutCubic(float t) {
      float x = Mth.clamp(t, 0.0F, 1.0F);
      return x < 0.5F ? 4.0F * x * x * x : 1.0F - (float)Math.pow(-2.0 * x + 2.0, 3.0) / 2.0F;
   }

   private static int bmpWidth(String s, int scale) {
      return s == null || s.isEmpty() ? 0 : (s.length() * 6 - 1) * scale;
   }

   private static String trimBmp(String s, int maxPx, int scale) {
      if (s == null || maxPx <= 0) return "";
      int maxChars = Math.max(0, (maxPx / Math.max(1, scale) + 1) / 6);
      if (s.length() <= maxChars) return s;
      return maxChars <= 2 ? s.substring(0, maxChars) : s.substring(0, maxChars - 2) + "..";
   }

   private static void drawBmpText(GuiGraphics g, String s, int x, int y, int scale, int col) {
      if (s == null || s.isEmpty() || (col >>> 24) < 4) return;
      int cx = x;
      for (int i = 0; i < s.length(); i++) {
         byte[] glyph = glyphOf(Character.toUpperCase(s.charAt(i)));
         if (glyph != null) {
            for (int row = 0; row < 7; row++) {
               int bits = glyph[row];
               if (bits == 0) continue;
               for (int colBit = 0; colBit < 5; colBit++) {
                  if ((bits & (1 << (4 - colBit))) != 0) {
                     g.fill(cx + colBit * scale, y + row * scale, cx + (colBit + 1) * scale, y + (row + 1) * scale, col);
                  }
               }
            }
         }
         cx += 6 * scale;
      }
   }

   private static byte[] glyphOf(char ch) {
      return switch (ch) {
         case 'A' -> new byte[]{0x0E, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11};
         case 'B' -> new byte[]{0x1E, 0x11, 0x11, 0x1E, 0x11, 0x11, 0x1E};
         case 'C' -> new byte[]{0x0E, 0x11, 0x10, 0x10, 0x10, 0x11, 0x0E};
         case 'D' -> new byte[]{0x1C, 0x12, 0x11, 0x11, 0x11, 0x12, 0x1C};
         case 'E' -> new byte[]{0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x1F};
         case 'F' -> new byte[]{0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x10};
         case 'G' -> new byte[]{0x0E, 0x11, 0x10, 0x17, 0x11, 0x11, 0x0F};
         case 'H' -> new byte[]{0x11, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11};
         case 'I' -> new byte[]{0x0E, 0x04, 0x04, 0x04, 0x04, 0x04, 0x0E};
         case 'J' -> new byte[]{0x07, 0x02, 0x02, 0x02, 0x12, 0x12, 0x0C};
         case 'K' -> new byte[]{0x11, 0x12, 0x14, 0x18, 0x14, 0x12, 0x11};
         case 'L' -> new byte[]{0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x1F};
         case 'M' -> new byte[]{0x11, 0x1B, 0x15, 0x15, 0x11, 0x11, 0x11};
         case 'N' -> new byte[]{0x11, 0x19, 0x15, 0x13, 0x11, 0x11, 0x11};
         case 'O' -> new byte[]{0x0E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E};
         case 'P' -> new byte[]{0x1E, 0x11, 0x11, 0x1E, 0x10, 0x10, 0x10};
         case 'Q' -> new byte[]{0x0E, 0x11, 0x11, 0x11, 0x15, 0x12, 0x0D};
         case 'R' -> new byte[]{0x1E, 0x11, 0x11, 0x1E, 0x14, 0x12, 0x11};
         case 'S' -> new byte[]{0x0F, 0x10, 0x10, 0x0E, 0x01, 0x01, 0x1E};
         case 'T' -> new byte[]{0x1F, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04};
         case 'U' -> new byte[]{0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E};
         case 'V' -> new byte[]{0x11, 0x11, 0x11, 0x11, 0x11, 0x0A, 0x04};
         case 'W' -> new byte[]{0x11, 0x11, 0x11, 0x15, 0x15, 0x1B, 0x11};
         case 'X' -> new byte[]{0x11, 0x11, 0x0A, 0x04, 0x0A, 0x11, 0x11};
         case 'Y' -> new byte[]{0x11, 0x11, 0x0A, 0x04, 0x04, 0x04, 0x04};
         case 'Z' -> new byte[]{0x1F, 0x01, 0x02, 0x04, 0x08, 0x10, 0x1F};
         case '0' -> new byte[]{0x0E, 0x11, 0x13, 0x15, 0x19, 0x11, 0x0E};
         case '1' -> new byte[]{0x04, 0x0C, 0x04, 0x04, 0x04, 0x04, 0x0E};
         case '2' -> new byte[]{0x0E, 0x11, 0x01, 0x06, 0x08, 0x10, 0x1F};
         case '3' -> new byte[]{0x1E, 0x01, 0x01, 0x0E, 0x01, 0x01, 0x1E};
         case '4' -> new byte[]{0x02, 0x06, 0x0A, 0x12, 0x1F, 0x02, 0x02};
         case '5' -> new byte[]{0x1F, 0x10, 0x1E, 0x01, 0x01, 0x11, 0x0E};
         case '6' -> new byte[]{0x0E, 0x10, 0x1E, 0x11, 0x11, 0x11, 0x0E};
         case '7' -> new byte[]{0x1F, 0x01, 0x02, 0x04, 0x08, 0x08, 0x08};
         case '8' -> new byte[]{0x0E, 0x11, 0x11, 0x0E, 0x11, 0x11, 0x0E};
         case '9' -> new byte[]{0x0E, 0x11, 0x11, 0x0F, 0x01, 0x02, 0x1C};
         case '.' -> new byte[]{0x00, 0x00, 0x00, 0x00, 0x00, 0x0C, 0x0C};
         case ',' -> new byte[]{0x00, 0x00, 0x00, 0x00, 0x04, 0x04, 0x08};
         case ':' -> new byte[]{0x00, 0x0C, 0x0C, 0x00, 0x0C, 0x0C, 0x00};
         case '-' -> new byte[]{0x00, 0x00, 0x00, 0x1F, 0x00, 0x00, 0x00};
         case '_' -> new byte[]{0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x1F};
         case '/' -> new byte[]{0x01, 0x01, 0x02, 0x04, 0x08, 0x10, 0x10};
         case '%' -> new byte[]{0x19, 0x19, 0x02, 0x04, 0x08, 0x13, 0x13};
         case '&' -> new byte[]{0x0C, 0x12, 0x14, 0x08, 0x15, 0x12, 0x0D};
         case '>' -> new byte[]{0x10, 0x08, 0x04, 0x02, 0x04, 0x08, 0x10};
         case '[' -> new byte[]{0x0E, 0x08, 0x08, 0x08, 0x08, 0x08, 0x0E};
         case ']' -> new byte[]{0x0E, 0x02, 0x02, 0x02, 0x02, 0x02, 0x0E};
         case '(' -> new byte[]{0x02, 0x04, 0x08, 0x08, 0x08, 0x04, 0x02};
         case ')' -> new byte[]{0x08, 0x04, 0x02, 0x02, 0x02, 0x04, 0x08};
         case '!' -> new byte[]{0x04, 0x04, 0x04, 0x04, 0x04, 0x00, 0x04};
         case '+' -> new byte[]{0x00, 0x04, 0x04, 0x1F, 0x04, 0x04, 0x00};
         case ' ' -> null;
         default -> new byte[]{0x00, 0x00, 0x04, 0x0E, 0x04, 0x00, 0x00};
      };
   }
}
