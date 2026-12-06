package ru.realdocs.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Shared rubber-stamp slam animation state for both 3D held stamps in-hand AND GUI screens
 * (DeskScreen APPROVED/DENIED verdict stamps, DocumentScreen & PassportScreen StampTool).
 */
public final class StampAnim {
   private static long handStart;
   private static final long HAND_MS = 460L;

   private StampAnim() {
   }

   /** Trigger 3D downward stamp-slam animation for the held rubber stamp item. */
   public static void triggerHand() {
      handStart = System.currentTimeMillis();
   }

   /** Returns normalized animation progress in (0..1], or 0 when idle. */
   public static float handProgress() {
      if (handStart == 0L) return 0.0F;
      long dt = System.currentTimeMillis() - handStart;
      if (dt < 0L || dt >= HAND_MS) {
         handStart = 0L;
         return 0.0F;
      }
      return (float)dt / HAND_MS;
   }

   /** Draws a crisp miniature wooden-and-brass rubber stamp icon at (x, y) (size 14x16). */
   public static void drawMiniStampIcon(GuiGraphics g, int x, int y, int inkRgb) {
      int ink = 0xFF000000 | (inkRgb & 0xFFFFFF);
      // Turned walnut knob
      g.fill(x + 4, y, x + 10, y + 4, 0xFF7D4F30);
      g.fill(x + 5, y + 1, x + 8, y + 2, 0xFFA46D46);
      // Tapered wood neck + brass collar
      g.fill(x + 6, y + 4, x + 8, y + 8, 0xFF5D3A22);
      g.fill(x + 5, y + 8, x + 9, y + 10, 0xFFD9B24C);
      // Hardwood base block
      g.fill(x + 1, y + 10, x + 13, y + 13, 0xFF6B4226);
      g.fill(x + 2, y + 10, x + 12, y + 11, 0xFF8C5B38);
      // Colored rubber ink die pad
      g.fill(x + 2, y + 13, x + 12, y + 15, ink);
   }

   /** Reusable Papers, Please style GUI rubber-stamp slam overlay! */
   public static final class GuiSlam {
      private long start;
      private int x;
      private int y;
      private int color;
      private String label = "";
      private static final long DURATION = 680L;

      public void trigger(int cx, int cy, int inkRgb, String text) {
         this.start = System.currentTimeMillis();
         this.x = cx;
         this.y = cy;
         this.color = 0xFF000000 | (inkRgb & 0xFFFFFF);
         this.label = text == null ? "" : text;
      }

      public boolean active() {
         return this.start > 0L && (System.currentTimeMillis() - this.start) < DURATION;
      }

      public void render(GuiGraphics g, Font font) {
         if (!this.active()) {
            this.start = 0L;
            return;
         }
         float t = (float)(System.currentTimeMillis() - this.start) / DURATION;

         // Phase 1 (0..0.24): fast downward slam onto paper
         // Phase 2 (0.24..0.52): firm press with ink ring & stamp impression flash
         // Phase 3 (0.52..1.0): wooden stamp lifts back up while ink impression fades out smoothly
         float lift;
         if (t < 0.24F) {
            float k = t / 0.24F;
            lift = (1.0F - k * k * k) * 58.0F;
         } else if (t < 0.52F) {
            lift = 0.0F;
         } else {
            float k = (t - 0.52F) / 0.48F;
            lift = (k * k) * 74.0F;
         }

         int shakeX = (t >= 0.22F && t < 0.34F) ? (int)(Mth.sin(t * 140.0F) * 2.5F) : 0;
         int cx = this.x + shakeX;
         int cy = this.y;

         // Expanding ink-impact shockwave & stamped ink badge after impact (t >= 0.22)
         if (t >= 0.22F) {
            float it = (t - 0.22F) / 0.78F;
            float alpha = it < 0.65F ? 1.0F : 1.0F - (it - 0.65F) / 0.35F;
            int a = Mth.clamp((int)(alpha * 225.0F), 0, 255);
            int ringR = 18 + (int)(it * 26.0F);
            int ringCol = (Mth.clamp((int)((1.0F - it) * 180.0F), 0, 255) << 24) | (this.color & 0xFFFFFF);
            Ui.outline(g, cx - ringR, cy - ringR / 2, ringR * 2, ringR, ringCol);

            if (!this.label.isEmpty() && a > 12) {
               int bw = Math.max(66, font.width(this.label) + 16);
               int bh = 20;
               int bx = cx - bw / 2;
               int by = cy - bh / 2;
               int bg = (Math.min(a, 185) << 24) | 0x00161412;
               int fg = (a << 24) | (this.color & 0xFFFFFF);
               g.fill(bx, by, bx + bw, by + bh, bg);
               Ui.outline(g, bx, by, bw, bh, fg);
               Ui.outline(g, bx + 2, by + 2, bw - 4, bh - 4, fg);
               g.drawCenteredString(font, this.label, cx, by + 6, fg);
            }
         }

         // Draw large 3D-styled wooden & brass stamp descending/lifting above the impact point
         if (t < 0.88F) {
            int sy = (int)(cy - lift);
            // Soft cast shadow on document below stamp
            int shadW = 22 + (int)(lift * 0.14F);
            int shadA = Mth.clamp((int)((1.0F - lift / 90.0F) * 110.0F), 0, 110);
            g.fill(cx - shadW, cy + 4, cx + shadW, cy + 12, shadA << 24);

            // Colored rubber ink pad (bottom)
            g.fill(cx - 22, sy + 1, cx + 22, sy + 6, this.color);
            // Black shock cushion
            g.fill(cx - 23, sy - 2, cx + 23, sy + 1, 0xFF23252A);
            // Hardwood walnut base mount
            g.fill(cx - 24, sy - 10, cx + 24, sy - 2, 0xFF6B4226);
            g.fill(cx - 22, sy - 10, cx + 22, sy - 8, 0xFF8C5B38);
            g.fill(cx - 12, sy - 7, cx + 12, sy - 5, 0xFFD8B04A); // brass nameplate
            // Brass ferrule collar
            g.fill(cx - 8, sy - 14, cx + 8, sy - 10, 0xFFD8B04A);
            g.fill(cx - 6, sy - 14, cx + 6, sy - 12, 0xFFF3D87E);
            // Turned walnut neck
            g.fill(cx - 5, sy - 26, cx + 5, sy - 14, 0xFF5D3A22);
            // Rounded walnut handle knob
            g.fill(cx - 11, sy - 40, cx + 11, sy - 26, 0xFF7D4F30);
            g.fill(cx - 9, sy - 42, cx + 9, sy - 24, 0xFF7D4F30);
            g.fill(cx - 7, sy - 39, cx - 1, sy - 33, 0xFFA66F48); // specular wood highlight
         }
      }
   }
}
