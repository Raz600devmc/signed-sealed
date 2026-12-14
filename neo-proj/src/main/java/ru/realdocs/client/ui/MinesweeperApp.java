package ru.realdocs.client.ui;

import java.util.Random;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import ru.realdocs.L;
import ru.realdocs.client.Sounds;

/**
 * Built-in authentic Windows 98 Minesweeper ("Сапёр 98") for OfficeOS 98 (ComputerScreen).
 * 9x9 beginner board, 10 mines, guaranteed safe first click, red LED counters, smiley reset.
 */
public final class MinesweeperApp {
   private static final int COLS = 9;
   private static final int ROWS = 9;
   private static final int MINES = 10;
   private static final int CELL = 16;
   private static final int[] NUM_COLORS = new int[]{
      0xFF000000, 0xFF0000FF, 0xFF008000, 0xFFFF0000, 0xFF000080, 0xFF800000, 0xFF008080, 0xFF000000, 0xFF606060
   };

   private final boolean[][] mine = new boolean[ROWS][COLS];
   private final boolean[][] open = new boolean[ROWS][COLS];
   private final boolean[][] flag = new boolean[ROWS][COLS];
   private final int[][] adj = new int[ROWS][COLS];

   private boolean generated;
   private boolean dead;
   private boolean won;
   private int flags;
   private int opened;
   private int hitR = -1;
   private int hitC = -1;
   private long startMs;
   private int finalSec;

   // Cached layout from render for mouse hit-testing
   private int bx;
   private int by;
   private int faceX;
   private int faceY;
   private int faceS = 20;

   public MinesweeperApp() {
      this.reset();
   }

   public void reset() {
      this.generated = false;
      this.dead = false;
      this.won = false;
      this.flags = 0;
      this.opened = 0;
      this.hitR = -1;
      this.hitC = -1;
      this.startMs = 0L;
      this.finalSec = 0;
      for (int r = 0; r < ROWS; r++) {
         for (int c = 0; c < COLS; c++) {
            this.mine[r][c] = false;
            this.open[r][c] = false;
            this.flag[r][c] = false;
            this.adj[r][c] = 0;
         }
      }
   }

   private void generate(int safeR, int safeC) {
      Random rnd = new Random();
      int placed = 0;
      while (placed < MINES) {
         int r = rnd.nextInt(ROWS);
         int c = rnd.nextInt(COLS);
         if (this.mine[r][c]) continue;
         if (Math.abs(r - safeR) <= 1 && Math.abs(c - safeC) <= 1) continue;
         this.mine[r][c] = true;
         placed++;
      }
      for (int r = 0; r < ROWS; r++) {
         for (int c = 0; c < COLS; c++) {
            int n = 0;
            for (int dr = -1; dr <= 1; dr++) {
               for (int dc = -1; dc <= 1; dc++) {
                  int nr = r + dr, nc = c + dc;
                  if (nr >= 0 && nr < ROWS && nc >= 0 && nc < COLS && this.mine[nr][nc]) n++;
               }
            }
            this.adj[r][c] = n;
         }
      }
      this.generated = true;
      this.startMs = System.currentTimeMillis();
   }

   private void reveal(int r, int c) {
      if (r < 0 || r >= ROWS || c < 0 || c >= COLS || this.open[r][c] || this.flag[r][c]) return;
      if (!this.generated) {
         this.generate(r, c);
      }
      this.open[r][c] = true;
      if (this.mine[r][c]) {
         this.dead = true;
         this.hitR = r;
         this.hitC = c;
         this.finalSec = this.elapsed();
         Sounds.play(Sounds.CLICK, 0.45F, 0.7F);
         return;
      }
      this.opened++;
      if (this.adj[r][c] == 0) {
         for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
               if (dr != 0 || dc != 0) this.reveal(r + dr, c + dc);
            }
         }
      }
      if (this.opened >= ROWS * COLS - MINES) {
         this.won = true;
         this.finalSec = this.elapsed();
         Sounds.play(Sounds.STAMP, 1.3F, 0.65F);
      }
   }

   private int elapsed() {
      if (!this.generated) return 0;
      if (this.dead || this.won) return this.finalSec;
      return (int)Math.min(999L, (System.currentTimeMillis() - this.startMs) / 1000L);
   }

   public boolean mouseClicked(double mx, double my, int btn) {
      if (mx >= this.faceX && mx < this.faceX + this.faceS && my >= this.faceY && my < this.faceY + this.faceS) {
         this.reset();
         Sounds.play(Sounds.CLICK, 1.5F, 0.4F);
         return true;
      }
      if (this.dead || this.won) return false;
      int gw = COLS * CELL;
      int gh = ROWS * CELL;
      if (mx >= this.bx && mx < this.bx + gw && my >= this.by && my < this.by + gh) {
         int c = (int)((mx - this.bx) / CELL);
         int r = (int)((my - this.by) / CELL);
         if (btn == 1) {
            if (!this.open[r][c]) {
               this.flag[r][c] = !this.flag[r][c];
               this.flags += this.flag[r][c] ? 1 : -1;
               Sounds.play(Sounds.CLICK, 1.7F, 0.35F);
            }
            return true;
         }
         if (btn == 0 && !this.flag[r][c]) {
            this.reveal(r, c);
            if (!this.dead && !this.won) {
               Sounds.play(Sounds.CLICK, 1.35F, 0.35F);
            }
            return true;
         }
      }
      return false;
   }

   public void render(GuiGraphics g, Font font, int cx, int cy, int cw, int ch) {
      int gw = COLS * CELL;
      int gh = ROWS * CELL;
      int panelW = gw + 12;
      int panelH = gh + 44;
      int px = cx + (cw - panelW) / 2;
      int py = cy + Math.max(4, (ch - panelH) / 2 - 4);

      // Classic Win98 raised frame
      g.fill(px, py, px + panelW, py + panelH, 0xFFC0C0C0);
      bevel(g, px, py, panelW, panelH, true);

      // Top HUD bar (sunken)
      int hx = px + 6;
      int hy = py + 6;
      int hw = gw;
      int hh = 26;
      bevel(g, hx, hy, hw, hh, false);

      // Left red LED counter: remaining mines
      int rem = Math.max(-99, Math.min(999, MINES - this.flags));
      drawLed(g, font, hx + 4, hy + 4, String.format("%03d", Math.max(0, rem)));

      // Center smiley reset button
      this.faceX = hx + (hw - this.faceS) / 2;
      this.faceY = hy + 3;
      g.fill(this.faceX, this.faceY, this.faceX + this.faceS, this.faceY + this.faceS, 0xFFC0C0C0);
      bevel(g, this.faceX, this.faceY, this.faceS, this.faceS, true);
      // Yellow circle face
      g.fill(this.faceX + 4, this.faceY + 4, this.faceX + 16, this.faceY + 16, 0xFFFFFF00);
      g.fill(this.faceX + 7, this.faceY + 7, this.faceX + 9, this.faceY + 9, 0xFF000000);
      g.fill(this.faceX + 11, this.faceY + 7, this.faceX + 13, this.faceY + 9, 0xFF000000);
      if (this.dead) {
         g.fill(this.faceX + 7, this.faceY + 13, this.faceX + 13, this.faceY + 14, 0xFFAA0000);
      } else if (this.won) {
         g.fill(this.faceX + 6, this.faceY + 7, this.faceX + 14, this.faceY + 9, 0xFF101010);
         g.fill(this.faceX + 7, this.faceY + 12, this.faceX + 13, this.faceY + 13, 0xFF008000);
      } else {
         g.fill(this.faceX + 7, this.faceY + 12, this.faceX + 13, this.faceY + 13, 0xFF000000);
      }

      // Right red LED counter: timer
      drawLed(g, font, hx + hw - 34, hy + 4, String.format("%03d", this.elapsed()));

      // Minefield grid
      this.bx = px + 6;
      this.by = py + 36;
      bevel(g, this.bx - 2, this.by - 2, gw + 4, gh + 4, false);

      for (int r = 0; r < ROWS; r++) {
         for (int c = 0; c < COLS; c++) {
            int x = this.bx + c * CELL;
            int y = this.by + r * CELL;
            boolean showMine = this.dead && this.mine[r][c];
            if (this.open[r][c] || showMine) {
               int bg = (r == this.hitR && c == this.hitC) ? 0xFFFF2020 : 0xFFC0C0C0;
               g.fill(x, y, x + CELL, y + CELL, bg);
               g.fill(x, y, x + CELL, y + 1, 0xFF808080);
               g.fill(x, y, x + 1, y + CELL, 0xFF808080);
               if (this.mine[r][c]) {
                  g.fill(x + 4, y + 4, x + 12, y + 12, 0xFF111111);
                  g.fill(x + 7, y + 2, x + 9, y + 14, 0xFF111111);
                  g.fill(x + 2, y + 7, x + 14, y + 9, 0xFF111111);
                  g.fill(x + 5, y + 5, x + 7, y + 7, 0xFFFFFFFF);
               } else if (this.adj[r][c] > 0) {
                  String n = Integer.toString(this.adj[r][c]);
                  g.drawString(font, n, x + (CELL - font.width(n)) / 2 + 1, y + 4, NUM_COLORS[this.adj[r][c]], false);
               }
            } else {
               g.fill(x, y, x + CELL, y + CELL, 0xFFC0C0C0);
               bevel(g, x, y, CELL, CELL, true);
               if (this.flag[r][c]) {
                  g.fill(x + 7, y + 4, x + 9, y + 12, 0xFF000000);
                  g.fill(x + 5, y + 11, x + 11, y + 13, 0xFF000000);
                  g.fill(x + 4, y + 4, x + 8, y + 8, 0xFFE01818);
               }
            }
         }
      }

      String foot = this.won ? L.t("Победа! Время: ") + this.finalSec + L.t(" с")
         : (this.dead ? L.t("Вы подорвались! Нажмите на смайлик.") : L.t("ЛКМ — открыть · ПКМ — флажок"));
      int fc = this.won ? 0xFF007800 : (this.dead ? 0xFFB01010 : 0xFF404040);
      g.drawCenteredString(font, foot, px + panelW / 2, py + panelH + 4, fc);
   }

   private static void drawLed(GuiGraphics g, Font font, int x, int y, String text) {
      g.fill(x, y, x + 30, y + 18, 0xFF100000);
      bevel(g, x, y, 30, 18, false);
      g.drawCenteredString(font, text, x + 15, y + 5, 0xFFFF2020);
   }

   private static void bevel(GuiGraphics g, int x, int y, int w, int h, boolean raised) {
      int lt = raised ? 0xFFFFFFFF : 0xFF808080;
      int rb = raised ? 0xFF808080 : 0xFFFFFFFF;
      g.fill(x, y, x + w, y + 1, lt);
      g.fill(x, y, x + 1, y + h, lt);
      g.fill(x, y + h - 1, x + w, y + h, rb);
      g.fill(x + w - 1, y, x + w, y + h, rb);
   }
}
