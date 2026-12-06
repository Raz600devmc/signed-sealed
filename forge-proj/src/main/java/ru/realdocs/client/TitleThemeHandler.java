package ru.realdocs.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import ru.realdocs.L;
import ru.realdocs.ModSounds;
import ru.realdocs.RealDocs;
import ru.realdocs.client.screen.ClientConfigScreen;

/**
 * Optional Signed & Sealed Main Menu presentation (Forge 1.20.1):
 * - Independently controlled by {@link ClientConfig#customTitleScreen} and {@link ClientConfig#titleScreenMusic}.
 * - Replaces the vanilla TitleScreen panorama with the dusk border-checkpoint booth artwork (smooth mouse parallax & vignette).
 * - Loops the original "Checkpoint Duty" main theme on title/menu screens with configurable volume.
 * - Clicking the bottom-left mod badge opens {@link ClientConfigScreen}.
 */
public final class TitleThemeHandler {
   public static final ResourceLocation TITLE_BG = new ResourceLocation("signedsealed", "textures/gui/title_bg.png");
   public static final ResourceLocation MOD_LOGO = new ResourceLocation("signedsealed", "textures/gui/logo.png");
   private static final int BG_W = 1024;
   private static final int BG_H = 576;

   private static final LogoRenderer LOGO_RENDERER = new LogoRenderer(false);
   private static SoundInstance menuMusic = null;
   private static float activeGain = -1.0F;
   private static double smoothMx = 0.5;
   private static double smoothMy = 0.5;
   private static long lastRenderNs = 0L;

   // Cached clickable bounds for the bottom-left mod branding / settings badge
   private static int badgeX;
   private static int badgeY;
   private static int badgeW;
   private static int badgeH;
   private static boolean badgeVisible;

   private TitleThemeHandler() {
   }

   /** Called when ClientConfig changes so music toggles or volume changes take effect immediately. */
   public static void onConfigChanged() {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null) {
         return;
      }
      if (!ClientConfig.titleScreenMusic || Math.abs(ClientConfig.musicGain() - activeGain) > 0.005F) {
         stopMenuMusic(mc);
      }
   }

   /** Called on client tick to manage looping main-menu music cleanly. */
   public static void tickMusic() {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null) return;

      if (!ClientConfig.titleScreenMusic) {
         stopMenuMusic(mc);
         return;
      }

      boolean inMenus = mc.level == null;
      if (!inMenus) {
         stopMenuMusic(mc);
         return;
      }

      if (mc.getOverlay() != null) {
         return;
      }

      try {
         mc.getMusicManager().stopPlaying();
      } catch (Throwable ignored) {
      }

      if (!RetroBootOverlay.isMusicReady()) {
         return;
      }

      float gain = ClientConfig.musicGain();
      float musicVol = mc.options.getSoundSourceVolume(SoundSource.MUSIC);
      float masterVol = mc.options.getSoundSourceVolume(SoundSource.MASTER);
      if (gain <= 0.001F || musicVol <= 0.001F || masterVol <= 0.001F) {
         stopMenuMusic(mc);
         return;
      }

      if (menuMusic == null || !mc.getSoundManager().isActive(menuMusic)) {
         try {
            activeGain = gain;
            menuMusic = new SimpleSoundInstance(
               ModSounds.MUSIC_CHECKPOINT.get().getLocation(),
               SoundSource.MUSIC,
               gain,
               1.0F,
               SoundInstance.createUnseededRandom(),
               true,
               0,
               SoundInstance.Attenuation.NONE,
               0.0,
               0.0,
               0.0,
               true
            );
            mc.getSoundManager().play(menuMusic);
         } catch (Throwable ignored) {
         }
      }
   }

   private static void stopMenuMusic(Minecraft mc) {
      if (menuMusic != null) {
         try {
            mc.getSoundManager().stop(menuMusic);
         } catch (Throwable ignored) {
         }
         menuMusic = null;
         activeGain = -1.0F;
      }
   }

   /** Clicking the bottom-left mod badge on the custom TitleScreen opens the Retro Config screen. */
   public static boolean handleTitleClick(Screen screen, double mx, double my, int button) {
      if (button != 0 || !ClientConfig.customTitleScreen || !badgeVisible || screen == null || screen.getClass() != TitleScreen.class) {
         return false;
      }
      if (RetroBootOverlay.isIntroActive()) {
         return false;
      }
      if (mx >= badgeX && mx <= badgeX + badgeW && my >= badgeY && my <= badgeY + badgeH) {
         Minecraft.getInstance().setScreen(new ClientConfigScreen(screen));
         return true;
      }
      return false;
   }

   /**
    * Renders our custom TitleScreen background + vanilla logo & widgets + RetroBootOverlay on top.
    * Returns true if handled (caller should cancel default TitleScreen render).
    */
   public static boolean renderCustomTitle(Screen screen, GuiGraphics g, int mx, int my, float pt) {
      if (!ClientConfig.customTitleScreen) {
         badgeVisible = false;
         return false;
      }
      if (!renderTitleWithoutBoot(screen, g, mx, my, pt)) {
         return false;
      }
      RetroBootOverlay.onScreenRenderPost(screen, g);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      return true;
   }

   /** Renders custom TitleScreen background + vanilla logo & widgets without the boot overlay. */
   public static boolean renderTitleWithoutBoot(Screen screen, GuiGraphics g, int mx, int my, float pt) {
      if (!ClientConfig.customTitleScreen || screen == null || screen.getClass() != TitleScreen.class) {
         badgeVisible = false;
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      int w = screen.width;
      int h = screen.height;
      Font font = mc.font;

      long now = System.nanoTime();
      double dt = lastRenderNs == 0L ? 0.016 : Math.min(0.1, (now - lastRenderNs) / 1_000_000_000.0);
      lastRenderNs = now;

      double targetMx = w > 0 ? Math.max(0.0, Math.min(1.0, (double)mx / (double)w)) : 0.5;
      double targetMy = h > 0 ? Math.max(0.0, Math.min(1.0, (double)my / (double)h)) : 0.5;
      double follow = 1.0 - Math.exp(-dt * 4.2);
      smoothMx += (targetMx - smoothMx) * follow;
      smoothMy += (targetMy - smoothMy) * follow;

      double sec = now / 1_000_000_000.0;
      double breath = 1.04 + 0.010 * Math.sin(sec * 0.30);

      double scale = Math.max((double)w / (double)BG_W, (double)h / (double)BG_H) * breath;
      int drawW = (int)Math.ceil(BG_W * scale);
      int drawH = (int)Math.ceil(BG_H * scale);
      int extraX = Math.max(0, drawW - w);
      int extraY = Math.max(0, drawH - h);
      int ox = -(int)Math.round(extraX * (0.5 + (smoothMx - 0.5) * 0.45));
      int oy = -(int)Math.round(extraY * (0.5 + (smoothMy - 0.5) * 0.38));

      RenderSystem.enableBlend();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      g.blit(TITLE_BG, ox, oy, drawW, drawH, 0.0F, 0.0F, BG_W, BG_H, BG_W, BG_H);

      // Warm cinematic twilight vignette & central readability scrim
      g.fillGradient(0, 0, w, Math.min(118, h / 2), 0x8010141B, 0x0010141B);
      g.fillGradient(0, Math.max(0, h - 76), w, h, 0x0010141B, 0x960D1117);
      int scrimW = Math.min(248, w - 24);
      int scrimX = (w - scrimW) / 2;
      int scrimTop = Math.max(76, h / 4 + 34);
      int scrimBot = Math.min(h - 24, scrimTop + 162);
      if (scrimBot > scrimTop) {
         g.fillGradient(scrimX, scrimTop, scrimX + scrimW, scrimBot, 0x3210151D, 0x4410151D);
      }

      // Official Minecraft Logo at top center
      LOGO_RENDERER.renderLogo(g, w, 1.0F);

      // Sleek golden Signed & Sealed ribbon below Minecraft title
      String tag = "SIGNED & SEALED  ·  v" + RealDocs.VERSION;
      int tw = font.width(tag);
      int bx = w / 2 - tw / 2;
      int by = 82;
      g.fill(bx - 8, by - 2, bx + tw + 8, by + 11, 0x90181617);
      g.fill(bx - 8, by - 2, bx + tw + 8, by - 1, 0xC4CCA856);
      g.fill(bx - 8, by + 10, bx + tw + 8, by + 11, 0xC4CCA856);
      g.drawString(font, tag, bx, by + 1, 0xFFF3D98C, true);

      // Render all vanilla + Forge widgets natively
      for (GuiEventListener child : screen.children()) {
         if (child instanceof Renderable r) {
            r.render(g, mx, my, pt);
         }
      }

      // Bottom-left mod branding & quick-settings badge
      String line1 = "Signed & Sealed " + RealDocs.VERSION;
      String line2 = ClientConfig.titleScreenMusic ? "♪ Checkpoint Duty" : "⚙ " + L.t("Настройки ретро");
      int bw = Math.max(152, Math.max(font.width(line1), font.width(line2)) + 36);
      int bh = 26;
      int px = 8;
      int py = h - bh - 18;
      if (py > 40) {
         badgeX = px;
         badgeY = py;
         badgeW = bw;
         badgeH = bh;
         badgeVisible = true;
         boolean hov = mx >= px && mx <= px + bw && my >= py && my <= py + bh;
         g.fill(px, py, px + bw, py + bh, hov ? 0xBC1B2330 : 0x9E131922);
         g.fill(px, py, px + bw, py + 1, hov ? 0xDCE5C36B : 0xA8C9A24B);
         g.fill(px, py + bh - 1, px + bw, py + bh, 0x60000000);
         g.fill(px, py, px + 1, py + bh, 0x80C9A24B);
         g.fill(px + bw - 1, py, px + bw, py + bh, 0x60000000);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         g.blit(MOD_LOGO, px + 3, py + 3, 20, 20, 0.0F, 0.0F, 512, 512, 512, 512);
         g.drawString(font, line1, px + 27, py + 4, 0xFFF4E6BE, false);
         g.drawString(font, line2, px + 27, py + 14, ClientConfig.titleScreenMusic ? 0xFF96D9B2 : 0xFFB8C7D6, false);
      } else {
         badgeVisible = false;
      }

      String ver = "Minecraft " + mc.getLaunchedVersion() + " · Signed & Sealed " + RealDocs.VERSION;
      g.drawString(font, ver, 8, h - 11, 0xD0E4E8EE, true);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      return true;
   }
}
