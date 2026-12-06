package ru.realdocs.client.ui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import ru.realdocs.L;
import ru.realdocs.client.Sounds;
import ru.realdocs.data.NbtCodec;
import ru.realdocs.item.DocumentItem;
import ru.realdocs.item.ForgeryKitItem;
import ru.realdocs.item.PassportItem;

/**
 * Retro Win98 paperclip assistant ("Скрепыш" / Clippy) inside КанцОС 98.
 * Gives contextual tips for newcomers and reacts with a viral Easter egg when holding forgery gear!
 * Fully toggleable from the bubble or taskbar icon.
 */
public final class ClippyHelper {
   public static boolean enabled = true;

   private static final String FORGE_PROMPT = "Похоже, вы пытаетесь подделать паспорт. Помочь?";
   private static final String FORGE_REPLY = "Совет: не показывайте подделку пограничнику с сиреной! А вообще — я системная скрепка, я всё вижу.";

   private static final String[] TIPS = new String[]{
      "Похоже, вы оформляете документ. Не забудьте поставить печать для солидности!",
      "Подсказка: чтобы сканер и компьютер видели один архив, задайте им одинаковое имя сети.",
      "В Реестре можно проверить любой номер вида RD-000001 — подделка сразу всплывёт!",
      "Через «Отправить документ» можно послать бумагу сразу всей организации через @Название.",
      "Посылки в коробках теперь тоже можно отправлять через почтовый ящик — даже с сургучом!",
      "Проверяйте подозрительные документы УФ-лампой и лупой в окне просмотра.",
      "На Столе инспектора печати стоят в ряд — можно штамповать верхний документ в один клик!",
      "Если Пограничник НПС включил сирену — значит, кто-то принёс фальшивку или просроченный пропуск."
   };

   private int tipIndex = 0;
   private boolean showForgeReply = false;
   private boolean forgeMode = false;
   private String lastApp = "";

   // Cached interactive hitboxes (screen coords)
   private int clipX, clipY, clipW, clipH;
   private int nextX, nextY, nextW, nextH;
   private int hideX, hideY, hideW, hideH;
   private int trayX, trayY, trayW, trayH;
   private boolean bubbleVisible;

   public ClippyHelper() {
      this.detectContraband();
   }

   private boolean detectContraband() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return false;
      }
      Inventory inv = mc.player.getInventory();
      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack s = inv.getItem(i);
         if (s.isEmpty()) continue;
         if (s.getItem() instanceof ForgeryKitItem) {
            this.forgeMode = true;
            return true;
         }
         if (s.getItem() instanceof DocumentItem && NbtCodec.readDoc(s).forged) {
            this.forgeMode = true;
            return true;
         }
         if (s.getItem() instanceof PassportItem && NbtCodec.readPass(s).forged) {
            this.forgeMode = true;
            return true;
         }
      }
      this.forgeMode = false;
      return false;
   }

   public void onAppChanged(String appName) {
      if (appName == null) appName = "";
      if (!appName.equals(this.lastApp)) {
         this.lastApp = appName;
         this.showForgeReply = false;
         if (!this.detectContraband()) {
            switch (appName) {
               case "ARCHIVE" -> this.tipIndex = 1;
               case "REGISTRY" -> this.tipIndex = 2;
               case "SEND" -> this.tipIndex = 3;
               case "INBOX" -> this.tipIndex = 4;
               default -> {}
            }
         }
      }
   }

   private String currentText() {
      if (this.forgeMode) {
         return L.t(this.showForgeReply ? FORGE_REPLY : FORGE_PROMPT);
      }
      return L.t(TIPS[Math.floorMod(this.tipIndex, TIPS.length)]);
   }

   /** Renders the small paperclip toggle button in the КанцОС taskbar tray. */
   public void renderTaskbarToggle(GuiGraphics g, int x, int tbY, int mx, int my) {
      this.trayX = x;
      this.trayY = tbY + 3;
      this.trayW = 14;
      this.trayH = 12;
      boolean hov = mx >= this.trayX && mx < this.trayX + this.trayW && my >= this.trayY && my < this.trayY + this.trayH;
      int bg = enabled ? (hov ? 0xFFE6E6D0 : 0xFFD4D0C8) : (hov ? 0xFFC0C0C0 : 0xFFB0B0B0);
      g.fill(this.trayX, this.trayY, this.trayX + this.trayW, this.trayY + this.trayH, bg);
      g.fill(this.trayX, this.trayY, this.trayX + this.trayW, this.trayY + 1, enabled ? 0xFF808080 : 0xFFFFFFFF);
      g.fill(this.trayX, this.trayY + this.trayH - 1, this.trayX + this.trayW, this.trayY + this.trayH, enabled ? 0xFFFFFFFF : 0xFF404040);
      // Tiny paperclip icon inside tray button
      int col = enabled ? 0xFF103080 : 0xFF606060;
      g.fill(this.trayX + 4, this.trayY + 2, this.trayX + 10, this.trayY + 3, col);
      g.fill(this.trayX + 4, this.trayY + 2, this.trayX + 5, this.trayY + 9, col);
      g.fill(this.trayX + 9, this.trayY + 2, this.trayX + 10, this.trayY + 10, col);
      g.fill(this.trayX + 5, this.trayY + 9, this.trayX + 9, this.trayY + 10, col);
      g.fill(this.trayX + 6, this.trayY + 4, this.trayX + 7, this.trayY + 8, col);
   }

   /** Renders Clippy and the retro yellow Win98 speech bubble above the taskbar. */
   public void render(GuiGraphics g, Font font, int sx0, int sy0, int sw, int sh, int mx, int my) {
      this.bubbleVisible = enabled;
      if (!enabled) {
         return;
      }
      long ms = System.currentTimeMillis();
      int bob = (int)Math.round(Math.sin(ms / 420.0) * 1.6);
      boolean blink = (ms % 3400L) > 3260L;

      int tbY = sy0 + sh - 18;
      this.clipW = 24;
      this.clipH = 34;
      this.clipX = sx0 + sw - 34;
      this.clipY = tbY - this.clipH - 6 + bob;

      // 1) Retro pale-yellow speech bubble sitting cleanly above/left of Clippy
      String txt = this.currentText();
      int bw = Math.min(188, sw - 46);
      List<String> lines = Ui.wrap(font, txt, bw - 12);
      int textH = Math.max(1, lines.size()) * 10;
      int bh = textH + 26;
      int bx = Math.max(sx0 + 6, this.clipX + this.clipW - bw - 4);
      int by = Math.max(sy0 + 6, this.clipY - bh - 8);

      // Drop shadow
      g.fill(bx + 2, by + 2, bx + bw + 2, by + bh + 2, 0x60000000);
      // Cream-yellow Win98 tooltip box
      g.fill(bx, by, bx + bw, by + bh, 0xFFFFFFE1);
      Ui.outline(g, bx, by, bw, bh, 0xFF202020);
      // Speech tail pointing down to Clippy
      int tx = Math.min(bx + bw - 16, this.clipX + 6);
      g.fill(tx, by + bh - 1, tx + 9, by + bh + 4, 0xFFFFFFE1);
      g.fill(tx, by + bh, tx + 1, by + bh + 5, 0xFF202020);
      g.fill(tx + 8, by + bh, tx + 9, by + bh + 5, 0xFF202020);
      g.fill(tx + 1, by + bh + 4, tx + 8, by + bh + 5, 0xFF202020);

      // Text lines
      int ly = by + 6;
      for (String l : lines) {
         g.drawString(font, l, bx + 6, ly, 0xFF1A1A1A, false);
         ly += 10;
      }

      // Mini classic Win98 buttons inside bubble ("Помочь!" / "Ещё" + "Скрыть")
      String nextLbl = this.forgeMode && !this.showForgeReply ? L.t("Да, помоги!") : L.t("Ещё совет");
      String hideLbl = L.t("Скрыть");
      this.nextW = font.width(nextLbl) + 10;
      this.hideW = font.width(hideLbl) + 10;
      this.nextH = 13;
      this.hideH = 13;
      this.nextX = bx + 6;
      this.nextY = by + bh - 17;
      this.hideX = bx + bw - this.hideW - 6;
      this.hideY = this.nextY;

      drawMiniBtn(g, font, nextLbl, this.nextX, this.nextY, this.nextW, this.nextH, mx, my);
      drawMiniBtn(g, font, hideLbl, this.hideX, this.hideY, this.hideW, this.hideH, mx, my);

      // 2) Draw animated Paperclip character!
      drawPaperclip(g, this.clipX, this.clipY, blink, this.forgeMode);
   }

   private static void drawMiniBtn(GuiGraphics g, Font font, String label, int x, int y, int w, int h, int mx, int my) {
      boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
      g.fill(x, y, x + w, y + h, hov ? 0xFFEAE6DC : 0xFFD4D0C8);
      g.fill(x, y, x + w, y + 1, 0xFFFFFFFF);
      g.fill(x, y, x + 1, y + h, 0xFFFFFFFF);
      g.fill(x, y + h - 1, x + w, y + h, 0xFF404040);
      g.fill(x + w - 1, y, x + w, y + h, 0xFF404040);
      g.drawString(font, label, x + (w - font.width(label)) / 2, y + 3, 0xFF000000, false);
   }

   private static void drawPaperclip(GuiGraphics g, int x, int y, boolean blink, boolean suspicious) {
      int out = 0xFF282C34;
      int wire = 0xFFC4CCD6;
      int hi = 0xFFF2F6FA;

      // Outer paperclip loop (rounded rectangle silhouette)
      g.fill(x + 4, y + 1, x + 20, y + 5, out);
      g.fill(x + 5, y + 2, x + 19, y + 4, wire);
      g.fill(x + 6, y + 2, x + 16, y + 3, hi);

      // Left outer stem
      g.fill(x + 2, y + 4, x + 6, y + 30, out);
      g.fill(x + 3, y + 4, x + 5, y + 29, wire);
      g.fill(x + 3, y + 5, x + 4, y + 24, hi);

      // Right outer stem
      g.fill(x + 18, y + 4, x + 22, y + 28, out);
      g.fill(x + 19, y + 4, x + 21, y + 27, wire);

      // Bottom U-bend
      g.fill(x + 4, y + 28, x + 20, y + 32, out);
      g.fill(x + 5, y + 29, x + 19, y + 31, wire);

      // Inner paperclip coil
      g.fill(x + 7, y + 10, x + 11, y + 27, out);
      g.fill(x + 8, y + 11, x + 10, y + 26, wire);
      g.fill(x + 13, y + 12, x + 17, y + 27, out);
      g.fill(x + 14, y + 13, x + 16, y + 26, wire);
      g.fill(x + 8, y + 24, x + 16, y + 28, out);
      g.fill(x + 9, y + 25, x + 15, y + 27, wire);

      // Expressive animated eyes!
      int ey = y + 8;
      if (blink) {
         g.fill(x + 4, ey + 2, x + 10, ey + 3, out);
         g.fill(x + 14, ey + 2, x + 20, ey + 3, out);
      } else {
         // Left eye
         g.fill(x + 4, ey, x + 11, ey + 6, out);
         g.fill(x + 5, ey + 1, x + 10, ey + 5, 0xFFFFFFFF);
         g.fill(x + 7, ey + 2, x + 9, ey + 4, 0xFF101014);
         // Right eye
         g.fill(x + 13, ey, x + 20, ey + 6, out);
         g.fill(x + 14, ey + 1, x + 19, ey + 5, 0xFFFFFFFF);
         g.fill(x + 16, ey + 2, x + 18, ey + 4, 0xFF101014);
      }

      // Expressive eyebrows (raised/angled if contraband detected!)
      int browY = suspicious ? ey - 3 : ey - 2;
      g.fill(x + 4, browY, x + 10, browY + 2, 0xFF202020);
      g.fill(x + 14, suspicious ? browY + 1 : browY, x + 20, (suspicious ? browY + 1 : browY) + 2, 0xFF202020);
   }

   public boolean mouseClicked(double mx, double my) {
      // Taskbar toggle icon always clickable!
      if (mx >= this.trayX && mx < this.trayX + this.trayW && my >= this.trayY && my < this.trayY + this.trayH) {
         enabled = !enabled;
         ru.realdocs.client.ClientConfig.clippyEnabled = enabled;
         ru.realdocs.client.ClientConfig.save();
         if (enabled) {
            this.detectContraband();
            this.showForgeReply = false;
         }
         Sounds.play(Sounds.CLICK, 1.5F, 0.35F);
         return true;
      }

      if (!this.bubbleVisible) {
         return false;
      }

      if (mx >= this.hideX && mx < this.hideX + this.hideW && my >= this.hideY && my < this.hideY + this.hideH) {
         enabled = false;
         ru.realdocs.client.ClientConfig.clippyEnabled = false;
         ru.realdocs.client.ClientConfig.save();
         Sounds.play(Sounds.CLICK, 1.2F, 0.35F);
         return true;
      }

      if ((mx >= this.nextX && mx < this.nextX + this.nextW && my >= this.nextY && my < this.nextY + this.nextH)
         || (mx >= this.clipX && mx < this.clipX + this.clipW && my >= this.clipY && my < this.clipY + this.clipH)) {
         if (this.forgeMode && !this.showForgeReply) {
            this.showForgeReply = true;
         } else {
            this.forgeMode = false;
            this.showForgeReply = false;
            this.tipIndex = (this.tipIndex + 1) % TIPS.length;
         }
         Sounds.play(Sounds.CLICK, 1.7F, 0.35F);
         return true;
      }

      return false;
   }
}
