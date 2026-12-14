package ru.realdocs.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import ru.realdocs.L;
import ru.realdocs.client.ClientOffice;
import ru.realdocs.client.ui.NameField;
import ru.realdocs.client.ui.StampAnim;
import ru.realdocs.client.ui.Ui;
import ru.realdocs.client.ui.UiField;
import ru.realdocs.client.ui.UiScreen;

/**
 * Inspector's Desk screen:
 * - Built-in Papers, Please verdict stamps (APPROVED green / DENIED red) with animated stamp slam!
 * - 4 custom stamp slots + 6 paper slots + owner lock settings.
 */
public final class DeskScreen extends UiScreen {
   private CompoundTag data;
   private String label;
   private String members;
   private boolean locked;
   private int x0;
   private int y0;
   private int w0;
   private int h0;
   private final StampAnim.GuiSlam slam = new StampAnim.GuiSlam();

   public DeskScreen(CompoundTag t) {
      super(Component.literal(L.t("Стол инспектора")));
      this.applyData(t);
   }

   public boolean isFor(CompoundTag t) {
      return t.getInt("X") == this.data.getInt("X")
         && t.getInt("Y") == this.data.getInt("Y")
         && t.getInt("Z") == this.data.getInt("Z");
   }

   public void update(CompoundTag t) {
      this.applyData(t);
      this.rebuildWidgets();
   }

   private void applyData(CompoundTag t) {
      this.data = t;
      this.label = t.getString("Label");
      this.members = t.getString("Members");
      this.locked = t.getBoolean("Locked");
   }

   private CompoundTag baseTag() {
      CompoundTag t = new CompoundTag();
      t.putInt("X", this.data.getInt("X"));
      t.putInt("Y", this.data.getInt("Y"));
      t.putInt("Z", this.data.getInt("Z"));
      return t;
   }

   @Override
   protected void init() {
      this.w0 = Math.min(548, this.width - 16);
      this.h0 = Math.min(344, this.height - 12);
      this.x0 = (this.width - this.w0) / 2;
      this.y0 = (this.height - this.h0) / 2;

      int colW = (this.w0 - 36) / 2;
      int lx = this.x0 + 12;
      int rx = lx + colW + 12;

      ListTag stamps = this.data.getList("Stamps", 10);
      ListTag papers = this.data.getList("Papers", 10);
      boolean hasStampableTop = !papers.isEmpty() && papers.getCompound(papers.size() - 1).getBoolean("Stampable");
      int slamTargetX = rx + colW / 2;
      int slamTargetY = this.y0 + 102;

      // Left column: 4 custom stamp slots (compact 20px rows -> ends at y0 + 116)
      int sy = this.y0 + 38;
      for (int i = 0; i < 4; i++) {
         int slot = i;
         CompoundTag st = i < stamps.size() ? stamps.getCompound(i) : new CompoundTag();
         if (st.getBoolean("Has")) {
            int col = st.getInt("Color") & 0xFFFFFF;
            String stName = st.getString("Name");
            if (hasStampableTop) {
               this.button(L.t("Штамп"), lx + colW - 106, sy, 52, 17, () -> {
                  this.slam.trigger(slamTargetX, slamTargetY, col, L.t(stName));
                  CompoundTag req = this.baseTag();
                  req.putInt("Slot", slot);
                  ClientOffice.req("desk_stamp_top", req);
               }).primary();
            }
            this.button(L.t("Взять"), lx + colW - 50, sy, 50, 17, () -> {
               CompoundTag req = this.baseTag();
               req.putInt("Slot", slot);
               ClientOffice.req("desk_take_stamp", req);
            });
         }
         sy += 20;
      }

      // Put item from hand button cleanly below the 4 stamp slots (y = y0 + 122)
      this.button(L.t("Положить из руки"), lx, this.y0 + 122, colW, 18, () -> ClientOffice.req("desk_put_hand", this.baseTag()));

      // Built-in Papers, Please checkpoint stamps: ENTRY (green), EXIT (blue) & DENIED (red)!
      int vy = this.y0 + 158;
      int bw = (colW - 8) / 3;
      this.button("✔ " + L.t("ВЪЕЗД"), lx, vy, bw, 20, () -> {
         this.slam.trigger(slamTargetX, slamTargetY, 0x1E8E3E, L.t("ВЪЕЗД"));
         CompoundTag req = this.baseTag();
         req.putString("Verdict", "approved");
         req.putBoolean("Approved", true);
         ClientOffice.req("desk_verdict", req);
      }).primary().enabled(hasStampableTop);

      this.button("✈ " + L.t("ВЫЕЗД"), lx + bw + 4, vy, bw, 20, () -> {
         this.slam.trigger(slamTargetX, slamTargetY, 0x1F56B3, L.t("ВЫЕЗД"));
         CompoundTag req = this.baseTag();
         req.putString("Verdict", "exit");
         req.putBoolean("Approved", true);
         ClientOffice.req("desk_verdict", req);
      }).selected(true).enabled(hasStampableTop);

      this.button("✘ " + L.t("ОТКАЗ"), lx + (bw + 4) * 2, vy, colW - (bw + 4) * 2, 20, () -> {
         this.slam.trigger(slamTargetX, slamTargetY, 0xC62020, L.t("ОТКАЗ"));
         CompoundTag req = this.baseTag();
         req.putString("Verdict", "denied");
         req.putBoolean("Approved", false);
         ClientOffice.req("desk_verdict", req);
      }).danger().enabled(hasStampableTop);

      // Electronic Queue "Next!" call button right below the verdict stamps!
      this.button("🔔 " + L.t("Следующий! (Очередь)"), rx, vy, colW, 20, () -> ClientOffice.req("desk_next_queue", this.baseTag())).primary();

      // Right column: up to 6 paper slots (spaced at 19px -> ends at y0 + 152, clear of owner strip!)
      int py = this.y0 + 38;
      for (int i = 0; i < papers.size() && i < 6; i++) {
         int slot = i;
         this.button(L.t("Взять"), rx + colW - 52, py, 52, 16, () -> {
            CompoundTag req = this.baseTag();
            req.putInt("Slot", slot);
            ClientOffice.req("desk_take_paper", req);
         });
         py += 19;
      }

      // Owner settings strip safely below verdict buttons & paper list (never overlaps even at small GUI scale!)
      boolean isOwner = this.data.getBoolean("IsOwner");
      int setY = Math.max(this.y0 + 204, this.y0 + this.h0 - 82);
      if (isOwner && setY + 42 < this.y0 + this.h0 - 24) {
         UiField lf = this.field(lx, setY, colW, L.t("например, Пост №1"), this.label, 40, s -> this.label = s);
         lf.label(L.t("Подпись стола"));
         NameField mf = this.nameField(rx, setY, colW, L.t("ники или @организация"), this.members, 400, s -> this.members = s, true, false);
         mf.label(L.t("Доступ, когда заперто"));
         this.button(this.locked ? L.t("Заперто") : L.t("Открыто для всех"), lx, setY + 22, colW, 18, () -> {
            this.locked = !this.locked;
            this.rebuildWidgets();
         }).selected(this.locked);
         this.button(L.t("Сохранить"), rx, setY + 22, 100, 18, () -> {
            CompoundTag req = this.baseTag();
            req.putString("Label", this.label);
            req.putString("Members", this.members);
            req.putBoolean("Locked", this.locked);
            ClientOffice.req("desk_save", req);
         }).primary();
      }

      this.button(L.t("Закрыть"), this.x0 + this.w0 - 78, this.y0 + this.h0 - 26, 66, 18, this::onClose).ghost();
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.renderBackground(g);
      String title = this.label.isBlank() ? L.t("Стол инспектора") : L.t("Стол инспектора") + " · " + this.label;
      Ui.card(g, this.font, this.x0, this.y0, this.w0, this.h0, title);

      int colW = (this.w0 - 36) / 2;
      int lx = this.x0 + 12;
      int rx = lx + colW + 12;

      Ui.section(g, this.font, L.t("Подставка для печатей (4)"), lx, this.y0 + 25, colW);
      ListTag stamps = this.data.getList("Stamps", 10);
      ListTag papers = this.data.getList("Papers", 10);
      boolean hasStampableTop = !papers.isEmpty() && papers.getCompound(papers.size() - 1).getBoolean("Stampable");

      int sy = this.y0 + 38;
      for (int i = 0; i < 4; i++) {
         CompoundTag st = i < stamps.size() ? stamps.getCompound(i) : new CompoundTag();
         if (st.getBoolean("Has")) {
            StampAnim.drawMiniStampIcon(g, lx, sy + 1, st.getInt("Color") & 0xFFFFFF);
            int maxW = colW - (hasStampableTop ? 128 : 72);
            g.drawString(this.font, Ui.ellipsize(this.font, L.t(st.getString("Name")), maxW), lx + 18, sy + 4, -1183755, false);
         } else {
            g.drawString(this.font, L.t("Свободный слот ") + (i + 1), lx + 2, sy + 4, -6253953, false);
         }
         sy += 20;
      }

      Ui.section(g, this.font, L.t("Штампы КПП (без печатей)"), lx, this.y0 + 144, colW);
      if (!hasStampableTop) {
         g.drawString(this.font, Ui.ellipsize(this.font, L.t("Положите паспорт или документ справа"), colW), lx, this.y0 + 182, -6253953, false);
      } else {
         StampAnim.drawMiniStampIcon(g, rx, this.y0 + 158, 0x1E8E3E);
         StampAnim.drawMiniStampIcon(g, rx + 16, this.y0 + 158, 0x1F56B3);
         StampAnim.drawMiniStampIcon(g, rx + 32, this.y0 + 158, 0xC62020);
         g.drawString(this.font, Ui.ellipsize(this.font, L.t("Штамп ставится на верхний ★ документ"), colW - 52), rx + 50, this.y0 + 163, -6253953, false);
      }

      Ui.section(g, this.font, L.t("Бумаги на столе (") + papers.size() + "/6)", rx, this.y0 + 25, colW);
      if (papers.isEmpty()) {
         g.drawString(this.font, L.t("На столе пусто."), rx + 2, this.y0 + 42, -6253953, false);
      } else {
         int py = this.y0 + 38;
         for (int i = 0; i < papers.size() && i < 6; i++) {
            String nm = L.t(papers.getCompound(i).getString("Name"));
            boolean isTop = i == papers.size() - 1;
            int col = isTop ? -1447447 : -5592406;
            String prefix = isTop ? "★ " : "• ";
            g.drawString(this.font, Ui.ellipsize(this.font, prefix + nm, colW - 58), rx + 2, py + 4, col, false);
            py += 19;
         }
      }

      g.drawString(this.font, L.t("Владелец: ") + this.data.getString("Owner"), lx, this.y0 + this.h0 - 21, -9543342, false);
      super.render(g, mx, my, pt);

      // Animated wooden rubber-stamp slam overlay!
      this.slam.render(g, this.font);
   }
}
