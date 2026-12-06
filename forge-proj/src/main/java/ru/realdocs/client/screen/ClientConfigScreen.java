package ru.realdocs.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.realdocs.L;
import ru.realdocs.RealDocs;
import ru.realdocs.client.ClientConfig;
import ru.realdocs.client.RetroBootOverlay;
import ru.realdocs.client.Sounds;
import ru.realdocs.client.TitleThemeHandler;
import ru.realdocs.client.ui.Ui;
import ru.realdocs.client.ui.UiButton;
import ru.realdocs.client.ui.UiScreen;

/**
 * Nostalgic Windows 98 "Display Properties" style client configuration screen for Signed & Sealed.
 * Features a live miniature CRT monitor preview, master presets, individual retro toggles,
 * music volume control, Clippy preference, and an instant BIOS intro preview button.
 */
public final class ClientConfigScreen extends UiScreen {
   private final Screen parent;
   private final boolean origLoading;
   private final boolean origIntro;
   private final boolean origWorld;
   private final boolean origTitle;
   private final boolean origMusic;
   private final int origVol;
   private final boolean origClippy;

   private int wx;
   private int wy;
   private int ww;
   private int wh;
   private int leftX;
   private int leftW;
   private int rightX;
   private int rightW;

   public ClientConfigScreen(Screen parent) {
      super(Component.literal(L.t("Настройки Signed & Sealed")));
      ClientConfig.load();
      this.parent = parent;
      this.origLoading = ClientConfig.retroLoadingScreen;
      this.origIntro = ClientConfig.retroStartupIntro;
      this.origWorld = ClientConfig.retroWorldLoading;
      this.origTitle = ClientConfig.customTitleScreen;
      this.origMusic = ClientConfig.titleScreenMusic;
      this.origVol = ClientConfig.titleMusicVolume;
      this.origClippy = ClientConfig.clippyEnabled;
   }

   private UiButton cbtn(String label, int x, int y, int w, int h, Runnable action) {
      return this.button(label, x, y, w, h, action).classic();
   }

   @Override
   protected void init() {
      this.ww = Math.min(488, this.width - 16);
      this.wh = Math.min(314, this.height - 14);
      this.wx = (this.width - this.ww) / 2;
      this.wy = (this.height - this.wh) / 2;

      this.leftX = this.wx + 12;
      this.leftW = Math.min(168, Math.max(132, this.ww * 35 / 100));
      this.rightX = this.leftX + this.leftW + 10;
      this.rightW = this.wx + this.ww - 12 - this.rightX;

      // Top-right close [X] button in title bar
      this.cbtn("×", this.wx + this.ww - 17, this.wy + 6, 11, 11, this::saveAndClose);

      // Left column preset & preview controls (below the miniature CRT monitor)
      int py = this.wy + 166;
      this.cbtn(L.t("Включить весь ретро-режим"), this.leftX, py, this.leftW, 18, () -> {
         ClientConfig.setAllRetro(true);
         TitleThemeHandler.onConfigChanged();
         Sounds.play(Sounds.CLICK, 1.5F, 0.35F);
         this.rebuildWidgets();
      }).selected(ClientConfig.retroLoadingScreen && ClientConfig.retroStartupIntro && ClientConfig.retroWorldLoading && ClientConfig.customTitleScreen && ClientConfig.titleScreenMusic);

      this.cbtn(L.t("Выключить всё (стандарт)"), this.leftX, py + 22, this.leftW, 18, () -> {
         ClientConfig.setAllRetro(false);
         TitleThemeHandler.onConfigChanged();
         Sounds.play(Sounds.CLICK, 1.2F, 0.35F);
         this.rebuildWidgets();
      }).selected(!ClientConfig.anyRetroEnabled());

      this.cbtn("▶ " + L.t("Просмотр BIOS-заставки"), this.leftX, py + 48, this.leftW, 18, () -> {
         Sounds.play(Sounds.CLICK, 1.6F, 0.35F);
         RetroBootOverlay.startPreview();
      });

      // Right column toggles inside the nostalgic Win98 groupbox
      int rx = this.rightX + 8;
      int rw = this.rightW - 16;
      int y = this.wy + 40;

      this.cbtn(check(ClientConfig.retroLoadingScreen) + L.t("Экран загрузки (OfficeOS 98)"), rx, y, rw, 18, () -> {
         ClientConfig.retroLoadingScreen = !ClientConfig.retroLoadingScreen;
         Sounds.play(Sounds.CLICK, 1.45F, 0.35F);
         this.rebuildWidgets();
      }).selected(ClientConfig.retroLoadingScreen);
      y += 30;

      this.cbtn(check(ClientConfig.retroStartupIntro) + L.t("Заставка BIOS / CRT в меню"), rx, y, rw, 18, () -> {
         ClientConfig.retroStartupIntro = !ClientConfig.retroStartupIntro;
         Sounds.play(Sounds.CLICK, 1.45F, 0.35F);
         this.rebuildWidgets();
      }).selected(ClientConfig.retroStartupIntro);
      y += 22;

      this.cbtn(check(ClientConfig.retroWorldLoading) + L.t("Экран загрузки мира (OfficeOS 98)"), rx, y, rw, 18, () -> {
         ClientConfig.retroWorldLoading = !ClientConfig.retroWorldLoading;
         Sounds.play(Sounds.CLICK, 1.45F, 0.35F);
         this.rebuildWidgets();
      }).selected(ClientConfig.retroWorldLoading);
      y += 22;

      this.cbtn(check(ClientConfig.customTitleScreen) + L.t("Кастомное главное меню (КПП)"), rx, y, rw, 18, () -> {
         ClientConfig.customTitleScreen = !ClientConfig.customTitleScreen;
         Sounds.play(Sounds.CLICK, 1.45F, 0.35F);
         this.rebuildWidgets();
      }).selected(ClientConfig.customTitleScreen);
      y += 22;

      this.cbtn(check(ClientConfig.titleScreenMusic) + L.t("Музыка «Checkpoint Duty» в меню"), rx, y, rw, 18, () -> {
         ClientConfig.titleScreenMusic = !ClientConfig.titleScreenMusic;
         TitleThemeHandler.onConfigChanged();
         Sounds.play(Sounds.CLICK, 1.45F, 0.35F);
         this.rebuildWidgets();
      }).selected(ClientConfig.titleScreenMusic);
      y += 25;

      // Volume stepper (inside Retro groupbox)
      y = this.wy + 164;
      this.cbtn("−", rx + rw - 46, y, 20, 16, () -> {
         ClientConfig.titleMusicVolume = Math.max(0, ClientConfig.titleMusicVolume - 10);
         TitleThemeHandler.onConfigChanged();
         Sounds.play(Sounds.CLICK, 1.3F, 0.35F);
         this.rebuildWidgets();
      }).enabled(ClientConfig.titleScreenMusic && ClientConfig.titleMusicVolume > 0);

      this.cbtn("+", rx + rw - 22, y, 20, 16, () -> {
         ClientConfig.titleMusicVolume = Math.min(100, ClientConfig.titleMusicVolume + 10);
         TitleThemeHandler.onConfigChanged();
         Sounds.play(Sounds.CLICK, 1.6F, 0.35F);
         this.rebuildWidgets();
      }).enabled(ClientConfig.titleScreenMusic && ClientConfig.titleMusicVolume < 100);

      // OfficeOS 98 section: Clippy toggle (centered in second groupbox)
      this.cbtn(check(ClientConfig.clippyEnabled) + L.t("Скрепка-помощник в «КанцОС 98»"), rx, this.wy + 214, rw, 18, () -> {
         ClientConfig.clippyEnabled = !ClientConfig.clippyEnabled;
         Sounds.play(Sounds.CLICK, 1.45F, 0.35F);
         this.rebuildWidgets();
      }).selected(ClientConfig.clippyEnabled);

      // Bottom Win98 Save & Cancel buttons
      int by = this.wy + this.wh - 27;
      this.cbtn(L.t("Сохранить"), this.wx + this.ww - 178, by, 84, 19, this::saveAndClose);
      this.cbtn(L.t("Отмена"), this.wx + this.ww - 88, by, 76, 19, this::cancelAndClose);
   }

   private static String check(boolean v) {
      return v ? "☑ " : "☐ ";
   }

   private void saveAndClose() {
      ClientConfig.save();
      Sounds.play(Sounds.CLICK, 1.5F, 0.35F);
      this.minecraft.setScreen(this.parent);
   }

   private void cancelAndClose() {
      ClientConfig.retroLoadingScreen = this.origLoading;
      ClientConfig.retroStartupIntro = this.origIntro;
      ClientConfig.retroWorldLoading = this.origWorld;
      ClientConfig.customTitleScreen = this.origTitle;
      ClientConfig.titleScreenMusic = this.origMusic;
      ClientConfig.titleMusicVolume = this.origVol;
      ClientConfig.clippyEnabled = this.origClippy;
      TitleThemeHandler.onConfigChanged();
      Sounds.play(Sounds.CLICK, 1.2F, 0.35F);
      this.minecraft.setScreen(this.parent);
   }

   @Override
   public void onClose() {
      this.saveAndClose();
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      double sec = System.nanoTime() / 1_000_000_000.0;

      // Cozy nostalgic sky-teal backdrop (softly dimmed if opened in-game over a world)
      if (this.minecraft != null && this.minecraft.level != null) {
         g.fillGradient(0, 0, this.width, this.height, 0xC4132836, 0xD40D1E2A);
      } else {
         RetroBootOverlay.drawSkyCloudsBackdrop(g, 0, 0, this.width, this.height, sec, 1.0F);
         g.fill(0, 0, this.width, this.height, 0x2409141C);
      }

      // Main classic Win98 Display Properties window
      String title = L.t("Свойства: Ретро-режим") + " · Signed & Sealed " + RealDocs.VERSION;
      RetroBootOverlay.drawWin98Window(g, this.font, this.wx, this.wy, this.ww, this.wh, title, 1.0F);

      // Left column: Iconic Win98 miniature CRT monitor preview!
      drawMiniMonitorPreview(g, this.leftX, this.wy + 30, this.leftW, 126, sec);

      // Right column: Recessed Win98 groupbox for Retro Mode options
      int gx = this.rightX;
      int gy = this.wy + 30;
      int gw = this.rightW;
      int gh = 162;
      drawGroupBox(g, gx, gy, gw, gh, L.t("Элементы ретро-режима"));

      // Helpful note under retroLoadingScreen
      g.drawString(this.font, Ui.ellipsize(this.font, L.t("Вступает в силу при следующем запуске"), gw - 18), gx + 10, this.wy + 59, 0xFF5A626B, false);

      // Volume gauge bar next to - / +
      int volY = this.wy + 164;
      String volLbl = L.t("Громкость музыки: ") + ClientConfig.titleMusicVolume + "%";
      g.drawString(this.font, volLbl, gx + 10, volY - 2, ClientConfig.titleScreenMusic ? 0xFF1C242C : 0xFF7B8086, false);
      int barX = gx + 10;
      int barY = volY + 9;
      int barW = Math.max(40, gw - 68);
      g.fill(barX, barY, barX + barW, barY + 6, 0xFFECE9E2);
      Ui.outline(g, barX, barY, barW, 6, 0xFF8A867E);
      int fillW = barW * ClientConfig.titleMusicVolume / 100;
      if (fillW > 2) {
         g.fill(barX + 1, barY + 1, barX + fillW - 1, barY + 5, ClientConfig.titleScreenMusic ? 0xFF2B679E : 0xFF9EA3A8);
      }

      // Second small groupbox for OfficeOS 98
      int ogY = gy + gh + 10;
      drawGroupBox(g, gx, ogY, gw, 40, L.t("КанцОС 98"));

      // Bottom separator line & config file hint
      int sepY = this.wy + this.wh - 35;
      g.fill(this.wx + 10, sepY, this.wx + this.ww - 10, sepY + 1, 0xFF9B968C);
      g.fill(this.wx + 10, sepY + 1, this.wx + this.ww - 10, sepY + 2, 0xFFF4F1EA);
      g.drawString(this.font, Ui.ellipsize(this.font, "config/signedsealed-client.toml", this.ww - 200), this.leftX, this.wy + this.wh - 22, 0xFF5D636B, false);

      super.render(g, mx, my, pt);
   }

   private void drawGroupBox(GuiGraphics g, int x, int y, int w, int h, String label) {
      g.fill(x, y, x + w, y + 1, 0xFF969188);
      g.fill(x, y + 1, x + w, y + 2, 0xFFF4F1EA);
      g.fill(x, y + h - 1, x + w, y + h, 0xFFF4F1EA);
      g.fill(x, y + h - 2, x + w, y + h - 1, 0xFF969188);
      g.fill(x, y, x + 1, y + h, 0xFF969188);
      g.fill(x + 1, y + 1, x + 2, y + h - 1, 0xFFF4F1EA);
      g.fill(x + w - 1, y, x + w, y + h, 0xFFF4F1EA);
      g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, 0xFF969188);

      int lw = this.font.width(label);
      g.fill(x + 8, y - 4, x + 14 + lw, y + 5, 0xFFDBD7CE);
      g.drawString(this.font, label, x + 11, y - 4, 0xFF1F3B66, false);
   }

   private void drawMiniMonitorPreview(GuiGraphics g, int x, int y, int w, int h, double sec) {
      // Soft recessed frame behind monitor
      int mw = Math.min(138, w - 8);
      int mh = 96;
      int mx = x + (w - mw) / 2;
      int my = y + 4;

      // Monitor casing (warm 1998 beige plastic)
      g.fill(mx + 2, my + 2, mx + mw + 2, my + mh + 2, 0x32000000);
      g.fillGradient(mx, my, mx + mw, my + mh, 0xFFD6CFC0, 0xFFC2BA9F);
      g.fill(mx, my, mx + mw, my + 1, 0xFFF2EDE0);
      g.fill(mx, my, mx + 1, my + mh, 0xFFEAE4D6);
      g.fill(mx, my + mh - 1, mx + mw, my + mh, 0xFF837C6E);
      g.fill(mx + mw - 1, my, mx + mw, my + mh, 0xFF837C6E);

      // Stand neck & base
      int neckW = 28;
      int baseW = 68;
      int cx = mx + mw / 2;
      g.fill(cx - neckW / 2, my + mh, cx + neckW / 2, my + mh + 10, 0xFFB5AE9C);
      g.fill(cx - neckW / 2, my + mh, cx + neckW / 2, my + mh + 2, 0xFF8D8677);
      g.fill(cx - baseW / 2, my + mh + 10, cx + baseW / 2, my + mh + 17, 0xFFC8C1B0);
      g.fill(cx - baseW / 2, my + mh + 10, cx + baseW / 2, my + mh + 11, 0xFFEAE4D6);
      g.fill(cx - baseW / 2, my + mh + 16, cx + baseW / 2, my + mh + 17, 0xFF7D7669);

      // Mini CRT glass recess
      int sx = mx + 9;
      int sy = my + 9;
      int sw = mw - 18;
      int sh = mh - 24;
      Ui.outline(g, sx - 2, sy - 2, sw + 4, sh + 4, 0xFF6B6558);
      Ui.outline(g, sx - 1, sy - 1, sw + 2, sh + 2, 0xFF282724);

      if (ClientConfig.customTitleScreen) {
         // Live scaled checkpoint booth artwork preview
         RenderSystem.enableBlend();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         g.blit(TitleThemeHandler.TITLE_BG, sx, sy, sw, sh, 0.0F, 0.0F, 1024, 576, 1024, 576);
         g.fill(sx + sw / 2 - 22, sy + 9, sx + sw / 2 + 22, sy + 14, 0xD0E8C66B);
         for (int i = 0; i < 3; i++) {
            g.fill(sx + sw / 2 - 24, sy + 24 + i * 11, sx + sw / 2 + 24, sy + 32 + i * 11, 0xB84A515E);
         }
      } else if (ClientConfig.retroLoadingScreen || ClientConfig.retroStartupIntro || ClientConfig.retroWorldLoading) {
         // Live animated OfficeOS 98 clouds + mini Win98 dialog preview
         RetroBootOverlay.drawSkyCloudsBackdrop(g, sx, sy, sw, sh, sec * 1.4, 1.0F);
         int dw = sw - 22;
         int dh = sh - 22;
         int dx = sx + 11;
         int dy = sy + 11;
         g.fill(dx, dy, dx + dw, dy + dh, 0xFFDBD7CE);
         g.fill(dx + 1, dy + 1, dx + dw - 1, dy + 8, 0xFF285888);
         int pBarW = dw - 12;
         int filled = (int)(pBarW * ((sec * 0.35) % 1.0));
         g.fill(dx + 6, dy + dh - 12, dx + 6 + pBarW, dy + dh - 6, 0xFFECE9E2);
         g.fill(dx + 6, dy + dh - 12, dx + 6 + filled, dy + dh - 6, 0xFF2C6AA3);
      } else {
         // Clean standard Minecraft preview
         g.fillGradient(sx, sy, sx + sw, sy + sh, 0xFF476985, 0xFF334C3E);
         String std = L.t("Стандарт");
         g.drawString(this.font, std, sx + (sw - this.font.width(std)) / 2, sy + sh / 2 - 4, 0xFFEAEFF5, true);
      }

      // Tiny music note badge in top-right of mini screen when menu music is enabled
      if (ClientConfig.titleScreenMusic) {
         g.fill(sx + sw - 14, sy + 3, sx + sw - 3, sy + 13, 0xA0132230);
         g.drawString(this.font, "♪", sx + sw - 11, sy + 4, 0xFF96E0B4, false);
      }

      // Mini LEDs on bottom bezel
      int ledY = my + mh - 9;
      boolean on = ClientConfig.anyRetroEnabled();
      g.fill(mx + mw - 14, ledY, mx + mw - 10, ledY + 3, on ? 0xFF52D681 : 0xFF8C8577);
      boolean blink = on && ((int)(sec * 4.5) % 2 == 0);
      g.fill(mx + mw - 21, ledY, mx + mw - 17, ledY + 3, blink ? 0xFFE6A949 : 0xFF7D6B48);

      // Status caption underneath stand
      String status = ClientConfig.anyRetroEnabled() ? L.t("Ретро-режим активен") : L.t("Стандартный режим");
      g.drawString(this.font, status, x + (w - this.font.width(status)) / 2, my + mh + 21, ClientConfig.anyRetroEnabled() ? 0xFF1F5436 : 0xFF5B6168, false);
   }
}
