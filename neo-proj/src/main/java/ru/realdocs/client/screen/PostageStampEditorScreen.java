package ru.realdocs.client.screen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import ru.realdocs.L;
import ru.realdocs.client.ClientOffice;
import ru.realdocs.client.ui.Ui;
import ru.realdocs.client.ui.UiField;
import ru.realdocs.client.ui.UiScreen;
import ru.realdocs.model.PostageStampModel;

/**
 * Interactive 16x16 Pixel-Art Postage Stamp Designer + 12 Real-World Historical Stamps + Server Catalog.
 */
public final class PostageStampEditorScreen extends UiScreen {
   private CompoundTag data;
   private PostageStampModel stamp;
   private final List<PostageStampModel> customCatalog = new ArrayList<>();
   private int tab; // 0 = Real-World (12), 1 = Server Custom Catalog
   private int catalogScroll;
   private int activeColor = 0xFFB8292F;
   private int tool; // 0 = Brush, 1 = Bucket Fill
   private boolean painting;

   private int x0;
   private int y0;
   private int w0;
   private int h0;
   private int canvasX;
   private int canvasY;
   private int cell = 9;

   public PostageStampEditorScreen(CompoundTag t) {
      super(Component.literal(L.t("Редактор почтовых марок")));
      this.apply(t);
   }

   public void update(CompoundTag t) {
      this.apply(t);
      this.rebuildWidgets();
   }

   private void apply(CompoundTag t) {
      this.data = t;
      if (t.contains("Current")) {
         this.stamp = localizePresetFields(PostageStampModel.fromTag(t.getCompound("Current")));
      } else if (this.stamp == null) {
         this.stamp = localizePresetFields(PostageStampModel.realWorldPresets().get(0).copy());
      }
      this.customCatalog.clear();
      ListTag cl = t.getList("Custom", 10);
      for (int i = 0; i < cl.size(); i++) {
         this.customCatalog.add(PostageStampModel.fromTag(cl.getCompound(i)));
      }
   }

   @Override
   protected void init() {
      this.w0 = Math.min(570, this.width - 16);
      this.h0 = Math.min(344, this.height - 14);
      this.x0 = (this.width - this.w0) / 2;
      this.y0 = (this.height - this.h0) / 2;
      this.cell = this.h0 < 306 ? 7 : 9;
      this.canvasX = this.x0 + 22;
      this.canvasY = this.y0 + 42;

      int ty = this.canvasY + PostageStampModel.H * this.cell + 10;
      this.button((this.tool == 0 ? "● " : "") + L.t("Кисть"), this.x0 + 14, ty, 52, 18, () -> {
         this.tool = 0;
         this.rebuildWidgets();
      }).selected(this.tool == 0);
      this.button((this.tool == 1 ? "● " : "") + L.t("Заливка"), this.x0 + 70, ty, 60, 18, () -> {
         this.tool = 1;
         this.rebuildWidgets();
      }).selected(this.tool == 1);
      this.button(L.t("Очистить"), this.x0 + 134, ty, 54, 18, () -> Arrays.fill(this.stamp.pixels, this.stamp.bg));

      int mx = this.x0 + 202;
      int mw = 162;
      UiField fName = this.field(mx, this.y0 + 44, mw, L.t("Название марки"), this.stamp.name, 28, v -> this.stamp.name = v);
      fName.label(L.t("Название"));

      UiField fCountry = this.field(mx, this.y0 + 78, mw, L.t("Страна / Город"), this.stamp.country, 24, v -> this.stamp.country = v);
      fCountry.label(L.t("Страна / Город"));

      UiField fVal = this.field(mx, this.y0 + 112, 76, "10¢", this.stamp.value, 10, v -> this.stamp.value = v);
      fVal.label(L.t("Номинал"));

      UiField fYear = this.field(mx + 82, this.y0 + 112, 80, "2026", this.stamp.year, 8, v -> this.stamp.year = v);
      fYear.label(L.t("Год"));

      this.button(L.t("Цвет рамки = активный"), mx, this.y0 + 138, mw, 18, () -> this.stamp.border = this.activeColor);
      this.button(L.t("Цвет фона = активный"), mx, this.y0 + 158, mw, 18, () -> this.stamp.bg = this.activeColor);

      this.button(L.t("Напечатать марку"), mx, this.y0 + this.h0 - 78, mw, 22, () -> {
         CompoundTag req = new CompoundTag();
         req.putBoolean("Offhand", this.data.getBoolean("Offhand"));
         req.put("Stamp", this.stamp.toTag());
         ClientOffice.req("pstamp_print", req);
         this.onClose();
      }).primary();

      this.button(L.t("Сохранить в каталог"), mx, this.y0 + this.h0 - 52, mw, 18, () -> {
         CompoundTag req = new CompoundTag();
         req.putBoolean("Offhand", this.data.getBoolean("Offhand"));
         req.put("Stamp", this.stamp.toTag());
         ClientOffice.req("pstamp_save_catalog", req);
      });

      this.button(L.t("Закрыть"), mx, this.y0 + this.h0 - 28, mw, 20, this::onClose).ghost();

      int rx = this.x0 + 374;
      int rw = this.w0 - 386;
      this.button((this.tab == 0 ? "▸ " : "") + L.t("Мировые (12)"), rx, this.y0 + 34, rw / 2 - 2, 18, () -> {
         this.tab = 0;
         this.catalogScroll = 0;
         this.rebuildWidgets();
      }).selected(this.tab == 0);
      this.button((this.tab == 1 ? "▸ " : "") + L.t("Игроков (") + this.customCatalog.size() + ")", rx + rw / 2 + 2, this.y0 + 34, rw - rw / 2 - 2, 18, () -> {
         this.tab = 1;
         this.catalogScroll = 0;
         this.rebuildWidgets();
      }).selected(this.tab == 1);

      List<PostageStampModel> list = this.tab == 0 ? PostageStampModel.realWorldPresets() : this.customCatalog;
      int maxVis = Math.max(1, (this.h0 - 94) / 22);
      int maxScroll = Math.max(0, list.size() - maxVis);
      this.catalogScroll = Math.min(this.catalogScroll, maxScroll);
      int ry = this.y0 + 58;
      for (int i = this.catalogScroll; i < Math.min(list.size(), this.catalogScroll + maxVis); i++) {
         PostageStampModel m = list.get(i);
         String label = Ui.ellipsize(this.font, L.t(m.name) + " (" + m.value + ")", rw - 10);
         this.button(label, rx, ry, rw, 20, () -> {
            this.stamp = localizePresetFields(m.copy());
            this.rebuildWidgets();
         });
         ry += 22;
      }
   }

   private static PostageStampModel localizePresetFields(PostageStampModel m) {
      if (m != null) {
         m.name = L.t(m.name);
         m.country = L.t(m.country);
      }
      return m;
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.renderBackground(g);
      Ui.card(g, this.font, this.x0, this.y0, this.w0, this.h0, L.t("Редактор почтовых марок · 16×16"));

      int cw = PostageStampModel.W * this.cell;
      int ch = PostageStampModel.H * this.cell;
      drawPerforatedFrame(g, this.canvasX - 6, this.canvasY - 6, cw + 12, ch + 12);

      for (int py = 0; py < PostageStampModel.H; py++) {
         for (int px = 0; px < PostageStampModel.W; px++) {
            int col = this.stamp.pixels[py * PostageStampModel.W + px] | 0xFF000000;
            int rx = this.canvasX + px * this.cell;
            int ry = this.canvasY + py * this.cell;
            g.fill(rx, ry, rx + this.cell, ry + this.cell, col);
         }
      }
      for (int i = 0; i <= PostageStampModel.W; i++) {
         g.fill(this.canvasX + i * this.cell, this.canvasY, this.canvasX + i * this.cell + 1, this.canvasY + ch, 0x22000000);
         g.fill(this.canvasX, this.canvasY + i * this.cell, this.canvasX + cw, this.canvasY + i * this.cell + 1, 0x22000000);
      }

      int palX = this.x0 + 16;
      int palY = this.canvasY + ch + 34;
      for (int i = 0; i < PostageStampModel.PALETTE.length; i++) {
         int sx = palX + (i % 8) * 22;
         int sy = palY + (i / 8) * 20;
         int col = PostageStampModel.PALETTE[i];
         g.fill(sx, sy, sx + 17, sy + 17, col);
         Ui.outline(g, sx, sy, 17, 17, col == this.activeColor ? 0xFFFFFFFF : 0xFF20242C);
      }
      g.drawString(this.font, L.t("ЛКМ — рисовать · ПКМ — пипетка"), this.x0 + 16, palY + 42, -6253953, false);

      int midX = this.x0 + 202;
      int pScale = this.h0 < 310 ? 2 : 3;
      drawStampMini(g, this.stamp, midX + (162 - PostageStampModel.W * pScale) / 2, this.y0 + 182, pScale);

      if (this.tab == 1 && this.customCatalog.isEmpty()) {
         g.drawString(this.font, L.t("Пока нет марок игроков"), this.x0 + 380, this.y0 + 66, -6253953, false);
      }

      super.render(g, mx, my, pt);
   }

   public static void drawPerforatedFrame(GuiGraphics g, int x, int y, int w, int h) {
      g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x55000000);
      g.fill(x, y, x + w, y + h, 0xFFF5F0E3);
      for (int i = 4; i < w - 4; i += 6) {
         g.fill(x + i, y - 1, x + i + 3, y + 2, 0xFF1F232A);
         g.fill(x + i, y + h - 2, x + i + 3, y + h + 1, 0xFF1F232A);
      }
      for (int i = 4; i < h - 4; i += 6) {
         g.fill(x - 1, y + i, x + 2, y + i + 3, 0xFF1F232A);
         g.fill(x + w - 2, y + i, x + w + 1, y + i + 3, 0xFF1F232A);
      }
   }

   public static void drawStampMini(GuiGraphics g, PostageStampModel m, int x, int y, int scale) {
      int w = PostageStampModel.W * scale;
      int h = PostageStampModel.H * scale;
      drawPerforatedFrame(g, x - 3, y - 3, w + 6, h + 6);
      for (int py = 0; py < PostageStampModel.H; py++) {
         for (int px = 0; px < PostageStampModel.W; px++) {
            int col = m.pixels[py * PostageStampModel.W + px] | 0xFF000000;
            g.fill(x + px * scale, y + py * scale, x + (px + 1) * scale, y + (py + 1) * scale, col);
         }
      }
   }

   private boolean paintAt(double mx, double my, int btn) {
      int px = (int)((mx - this.canvasX) / this.cell);
      int py = (int)((my - this.canvasY) / this.cell);
      if (px < 0 || py < 0 || px >= PostageStampModel.W || py >= PostageStampModel.H) {
         return false;
      }
      int idx = py * PostageStampModel.W + px;
      if (btn == 1) {
         this.activeColor = this.stamp.pixels[idx] | 0xFF000000;
         return true;
      }
      if (this.tool == 1) {
         floodFill(px, py, this.stamp.pixels[idx], this.activeColor);
      } else {
         this.stamp.pixels[idx] = this.activeColor;
      }
      return true;
   }

   private void floodFill(int sx, int sy, int target, int repl) {
      if (target == repl) return;
      ArrayDeque<int[]> q = new ArrayDeque<>();
      q.add(new int[]{sx, sy});
      while (!q.isEmpty()) {
         int[] c = q.poll();
         int x = c[0], y = c[1];
         if (x < 0 || y < 0 || x >= PostageStampModel.W || y >= PostageStampModel.H) continue;
         int idx = y * PostageStampModel.W + x;
         if (this.stamp.pixels[idx] != target) continue;
         this.stamp.pixels[idx] = repl;
         q.add(new int[]{x + 1, y});
         q.add(new int[]{x - 1, y});
         q.add(new int[]{x, y + 1});
         q.add(new int[]{x, y - 1});
      }
   }

   @Override
   public boolean mouseClicked(double mx, double my, int btn) {
      int palX = this.x0 + 16;
      int palY = this.canvasY + PostageStampModel.H * this.cell + 34;
      for (int i = 0; i < PostageStampModel.PALETTE.length; i++) {
         int sx = palX + (i % 8) * 22;
         int sy = palY + (i / 8) * 20;
         if (mx >= sx && mx <= sx + 17 && my >= sy && my <= sy + 17) {
            this.activeColor = PostageStampModel.PALETTE[i];
            return true;
         }
      }
      if (this.paintAt(mx, my, btn)) {
         this.painting = btn == 0;
         return true;
      }
      return super.mouseClicked(mx, my, btn);
   }

   @Override
   public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
      if (this.painting && btn == 0 && this.tool == 0) {
         this.paintAt(mx, my, 0);
         return true;
      }
      return super.mouseDragged(mx, my, btn, dx, dy);
   }

   @Override
   public boolean mouseReleased(double mx, double my, int btn) {
      this.painting = false;
      return super.mouseReleased(mx, my, btn);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double sx, double delta) {
      List<PostageStampModel> list = this.tab == 0 ? PostageStampModel.realWorldPresets() : this.customCatalog;
      int maxVis = Math.max(1, (this.h0 - 94) / 22);
      int maxScroll = Math.max(0, list.size() - maxVis);
      int next = Math.max(0, Math.min(maxScroll, this.catalogScroll + (delta < 0 ? 1 : -1)));
      if (next != this.catalogScroll) {
         this.catalogScroll = next;
         this.rebuildWidgets();
      }
      return true;
   }
}
