package ru.realdocs.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import ru.realdocs.L;
import ru.realdocs.client.ClientOffice;
import ru.realdocs.client.ui.Ui;
import ru.realdocs.client.ui.UiField;
import ru.realdocs.client.ui.UiScreen;

/** Configuration screen for the resizable LED Electronic Queue Display Board (1x1, 2x1, 3x1, 2x2). */
public final class QueueDisplayConfigScreen extends UiScreen {
   private static final int[][] SIZES = {{1, 1}, {2, 1}, {3, 1}, {2, 2}};
   private static final String[] SIZE_LABELS = {"1×1", "2×1", "3×1", "2×2 (Зал)"};
   private static final String[] COLORS = {"Красный/Зелёный", "Янтарный", "Неон-голубой", "Изумрудный"};

   private CompoundTag data;
   private String queueId;
   private String winNo;
   private String title;
   private int boardW;
   private int boardH;
   private int ledColor;
   private String members;
   private boolean locked;
   private int x0, y0, w0, h0;

   public QueueDisplayConfigScreen(CompoundTag t) {
      super(Component.literal(L.t("Настройка LED-табло очереди")));
      this.apply(t);
   }

   public boolean isFor(CompoundTag t) {
      return t.getLong("Pos") == this.data.getLong("Pos");
   }

   public void update(CompoundTag t) {
      this.apply(t);
      this.rebuildWidgets();
   }

   private void apply(CompoundTag t) {
      this.data = t;
      this.queueId = t.getString("QueueId");
      this.winNo = t.getString("WinNo");
      this.title = t.getString("Title");
      this.boardW = Math.max(1, Math.min(3, t.getInt("BW")));
      this.boardH = Math.max(1, Math.min(2, t.getInt("BH")));
      this.ledColor = Math.max(0, Math.min(3, t.getInt("Col")));
      this.members = t.getString("Members");
      this.locked = t.getBoolean("Locked");
   }

   private CompoundTag base() {
      CompoundTag t = new CompoundTag();
      t.putLong("Pos", this.data.getLong("Pos"));
      return t;
   }

   @Override
   protected void init() {
      this.w0 = Math.min(420, this.width - 20);
      this.h0 = Math.min(308, this.height - 16);
      this.x0 = (this.width - this.w0) / 2;
      this.y0 = (this.height - this.h0) / 2;
      int x = this.x0 + 14;
      int w = this.w0 - 28;

      // 1. Size preset selector (1x1, 2x1, 3x1, 2x2)
      int sw = (w - 12) / 4;
      int y = this.y0 + 50;
      for (int i = 0; i < SIZES.length; i++) {
         int bw = SIZES[i][0];
         int bh = SIZES[i][1];
         boolean sel = this.boardW == bw && this.boardH == bh;
         this.button(L.t(SIZE_LABELS[i]), x + i * (sw + 4), y, i == 3 ? w - 3 * (sw + 4) : sw, 18, () -> {
            this.boardW = bw;
            this.boardH = bh;
            this.rebuildWidgets();
         }).selected(sel);
      }

      // 2. Queue Channel + Window No + Custom Header Title
      y += 38;
      int third = (w - 8) / 3;
      UiField qf = this.field(x, y, third, "A / VIP", this.queueId, 4, v -> this.queueId = v);
      qf.label(L.t("Канал очереди"));
      UiField wf = this.field(x + third + 4, y, third, "01", this.winNo, 4, v -> this.winNo = v);
      wf.label(L.t("Номер окна"));
      UiField tf = this.field(x + (third + 4) * 2, y, w - (third + 4) * 2, L.t("ОЧЕРЕДЬ / КАССА"), this.title, 24, v -> this.title = v);
      tf.label(L.t("Заголовок шапки"));

      // 3. LED Color Theme
      y += 38;
      int cw = (w - 12) / 4;
      for (int i = 0; i < COLORS.length; i++) {
         int idx = i;
         this.button(L.t(COLORS[i]), x + i * (cw + 4), y, i == 3 ? w - 3 * (cw + 4) : cw, 18, () -> {
            this.ledColor = idx;
            this.rebuildWidgets();
         }).selected(this.ledColor == i);
      }

      // 4. Owner access settings
      y += 38;
      if (this.data.getBoolean("IsOwner")) {
         UiField mf = this.nameField(x, y, w - 104, L.t("ники или @организация"), this.members, 200, v -> this.members = v, true, false);
         mf.label(L.t("Доступ к вызову и настройке"));
         this.button(this.locked ? L.t("Заперто") : L.t("Открыто"), x + w - 98, y, 98, 18, () -> {
            this.locked = !this.locked;
            this.rebuildWidgets();
         }).selected(this.locked);
         y += 32;
      }

      // 5. Live queue controls
      int half = (w - 6) / 2;
      this.button("🔔 " + L.t("Вызвать следующего"), x, y, half, 20, () -> ClientOffice.req("queue_call", this.base()));
      this.button("↺ " + L.t("Сбросить очередь (00)"), x + half + 6, y, w - half - 6, 20, () -> ClientOffice.req("queue_reset", this.base())).danger();

      // Bottom save & close
      int by = this.y0 + this.h0 - 28;
      this.button(L.t("Сохранить"), x, by, 130, 20, () -> {
         CompoundTag req = this.base();
         req.putString("QueueId", this.queueId);
         req.putString("WinNo", this.winNo);
         req.putString("Title", this.title);
         req.putInt("BW", this.boardW);
         req.putInt("BH", this.boardH);
         req.putInt("Col", this.ledColor);
         req.putString("Members", this.members);
         req.putBoolean("Locked", this.locked);
         ClientOffice.req("queue_save", req);
      }).primary();
      this.button(L.t("Закрыть"), this.x0 + this.w0 - 84, by, 70, 20, this::onClose).ghost();
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.renderBackground(g);
      Ui.card(g, this.font, this.x0, this.y0, this.w0, this.h0, L.t("Настройка LED-табло очереди"));
      int x = this.x0 + 14;
      String status = L.t("Выдано талонов: ") + this.data.getInt("Issued")
         + "  ·  " + L.t("Обслуживается: ") + (this.data.getInt("Called") > 0 ? this.queueId + "-" + String.format("%02d", this.data.getInt("Called")) : "—");
      g.drawString(this.font, status, x, this.y0 + 25, 0xFF7BE89A, false);
      Ui.label(g, this.font, L.t("Размер табло (расширяется вправо и вверх)"), x + 1, this.y0 + 39);
      Ui.label(g, this.font, L.t("Цвет LED-индикации"), x + 1, this.y0 + 115);
      g.drawString(this.font, L.t("Подсказка: 2×2 отображает историю 3 последних вызовов!"), x, this.y0 + this.h0 - 44, 0xFF8C96A8, false);
      super.render(g, mx, my, pt);
      this.renderToast(g);
   }
}
