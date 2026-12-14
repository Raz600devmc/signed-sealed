package ru.realdocs.client.screen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import ru.realdocs.L;
import ru.realdocs.client.ClientOffice;
import ru.realdocs.client.Sounds;
import ru.realdocs.client.ui.NameField;
import ru.realdocs.client.ui.Ui;
import ru.realdocs.client.ui.UiField;
import ru.realdocs.client.ui.UiScreen;
import ru.realdocs.item.ParcelItem;
import ru.realdocs.model.MailModel;
import ru.realdocs.model.PostageStampModel;
import ru.realdocs.server.PostageStampService;

/** Packing, sealing, unsealing, and interactive click-to-place postage stamp GUI for cardboard mail parcels. */
public final class ParcelScreen extends UiScreen {
   private CompoundTag data;
   private String to;
   private String note;
   private int wax;
   private String codItem = "minecraft:emerald";
   private int codCnt = 0;
   private boolean draftEdited;
   private int invScroll;
   private int x0;
   private int y0;
   private int w0;
   private int h0;

   // Interactive stamp placement on the parcel surface
   private boolean placingStamp;
   private int stampIdx;
   private final List<Integer> invStampSlots = new ArrayList<>();
   private final List<PostageStampModel> invStampModels = new ArrayList<>();
   private final List<PostageStampModel.Placed> placedStamps = new ArrayList<>();
   private int boxX;
   private int boxY;
   private int boxW;
   private int boxH;

   public ParcelScreen(CompoundTag t) {
      super(Component.literal(L.t("Почтовая посылка")));
      this.apply(t, false);
   }

   public void update(CompoundTag t) {
      this.apply(t, true);
      this.rebuildWidgets();
   }

   private void apply(CompoundTag t, boolean preserveDraft) {
      boolean keepDraft = preserveDraft && this.draftEdited && this.data != null
         && this.data.getInt("State") == ParcelItem.OPEN && t.getInt("State") == ParcelItem.OPEN;
      this.data = t;
      if (!keepDraft) {
         this.to = t.getString("To");
         this.note = t.getString("Note");
         this.wax = t.getInt("Wax");
         this.codItem = t.contains("CodItem") ? t.getString("CodItem") : "minecraft:emerald";
         this.codCnt = t.getInt("CodCnt");
         this.draftEdited = false;
      }

      this.placedStamps.clear();
      ListTag pl = t.getList("PStamps", 10);
      for (int i = 0; i < pl.size(); i++) {
         this.placedStamps.add(PostageStampModel.Placed.fromTag(pl.getCompound(i)));
      }

      this.invStampSlots.clear();
      this.invStampModels.clear();
      ListTag is = t.getList("InvStamps", 10);
      for (int i = 0; i < is.size(); i++) {
         CompoundTag e = is.getCompound(i);
         this.invStampSlots.add(e.getInt("Slot"));
         this.invStampModels.add(PostageStampModel.fromTag(e.getCompound("Stamp")));
      }
      if (this.invStampModels.isEmpty() || this.placedStamps.size() >= PostageStampService.MAX_STAMPS) {
         this.placingStamp = false;
         this.stampIdx = 0;
      } else {
         this.stampIdx = Math.max(0, Math.min(this.stampIdx, this.invStampModels.size() - 1));
      }
   }

   private CompoundTag base() {
      CompoundTag t = new CompoundTag();
      t.putBoolean("Offhand", this.data.getBoolean("Offhand"));
      return t;
   }

   @Override
   protected void init() {
      this.w0 = Math.min(560, this.width - 16);
      this.h0 = Math.min(344, this.height - 14);
      this.x0 = (this.width - this.w0) / 2;
      this.y0 = (this.height - this.h0) / 2;

      int state = this.data.getInt("State");
      int lx = this.x0 + 14;
      int colW = (this.w0 - 40) / 2;
      int rx = lx + colW + 12;

      // Interactive parcel lid canvas area (bottom-right when packing, top-right when sealed/broken)
      if (state == ParcelItem.OPEN) {
         this.boxW = colW;
         this.boxH = Math.max(52, Math.min(82, this.h0 - 252));
         this.boxX = rx;
         this.boxY = this.y0 + this.h0 - this.boxH - 34;
      } else {
         this.boxW = 200;
         this.boxH = Math.max(84, Math.min(126, this.h0 - 208));
         this.boxX = this.x0 + this.w0 - this.boxW - 16;
         this.boxY = this.y0 + 38;
      }

      if (state == ParcelItem.OPEN) {
         NameField tf = this.nameField(lx, this.y0 + 38, colW, L.t("Ник получателя"), this.to, 32, s -> {
            this.to = s;
            this.draftEdited = true;
         }, false, false);
         tf.label(L.t("Кому (один игрок)"));

         UiField nf = this.field(rx, this.y0 + 38, colW, L.t("Опись вложения / заметка"), this.note, 120, s -> {
            this.note = s;
            this.draftEdited = true;
         });
         nf.label(L.t("Заметка на коробке"));

         ListTag packed = this.data.getList("Packed", 10);
         int py = this.y0 + 82;
         for (int i = 0; i < packed.size() && i < 6; i++) {
            int idx = i;
            this.button("−", lx + colW - 22, py, 22, 16, () -> {
               CompoundTag req = this.base();
               req.putInt("Index", idx);
               ClientOffice.req("parcel_unpack_slot", req);
            });
            py += 19;
         }

         ListTag inv = this.data.getList("Inv", 10);
         int visible = Math.max(2, Math.min(5, (this.boxY - 16 - (this.y0 + 82)) / 19));
         this.invScroll = Math.max(0, Math.min(this.invScroll, Math.max(0, inv.size() - visible)));
         int iy = this.y0 + 82;
         for (int i = 0; i < visible && i + this.invScroll < inv.size(); i++) {
            CompoundTag e = inv.getCompound(i + this.invScroll);
            int slot = e.getInt("Slot");
            this.button("+", rx + colW - 22, iy, 22, 16, () -> {
               CompoundTag req = this.base();
               req.putInt("Slot", slot);
               ClientOffice.req("parcel_pack", req);
            });
            iy += 19;
         }

         if (inv.size() > visible) {
            int arrowY = this.y0 + 82 + visible * 19;
            this.button("▲", rx + colW - 44, arrowY, 20, 14, () -> {
               this.invScroll = Math.max(0, this.invScroll - 1);
               this.rebuildWidgets();
            });
            this.button("▼", rx + colW - 22, arrowY, 20, 14, () -> {
               this.invScroll = Math.min(inv.size() - visible, this.invScroll + 1);
               this.rebuildWidgets();
            });
         }

         // Wax color picker + COD price controls
         int wy = this.y0 + this.h0 - 58;
         for (int i = 0; i < MailModel.WAX_RGB.length; i++) {
            int wi = i;
            this.button("", lx + i * 22, wy, 18, 16, () -> {
               this.wax = wi;
               this.draftEdited = true;
               this.rebuildWidgets();
            }).selected(this.wax == i);
         }
         int codY = this.y0 + this.h0 - 90;
         this.field(lx, codY, colW - 76, "minecraft:emerald", this.codItem, 64, s -> {
            this.codItem = s;
            this.draftEdited = true;
         });
         this.button("−", lx + colW - 72, codY, 20, 18, () -> {
            this.codCnt = Math.max(0, this.codCnt - 1);
            this.draftEdited = true;
            this.rebuildWidgets();
         });
         this.button("+", lx + colW - 20, codY, 20, 18, () -> {
            this.codCnt = Math.min(256, this.codCnt + 1);
            this.draftEdited = true;
            this.rebuildWidgets();
         });

         int by = this.y0 + this.h0 - 28;
         this.button(L.t("Запечатать сургучом"), lx, by, 142, 20, () -> {
            this.draftEdited = false;
            CompoundTag req = this.base();
            req.putString("To", this.to);
            req.putString("Note", this.note);
            req.putInt("Wax", this.wax);
            req.putString("CodItem", this.codItem);
            req.putInt("CodCnt", this.codCnt);
            ClientOffice.req("parcel_seal", req);
         }).primary();

         this.button(L.t("Сохранить"), lx + 148, by, 78, 20, () -> {
            this.draftEdited = false;
            CompoundTag req = this.base();
            req.putString("To", this.to);
            req.putString("Note", this.note);
            req.putInt("Wax", this.wax);
            req.putString("CodItem", this.codItem);
            req.putInt("CodCnt", this.codCnt);
            ClientOffice.req("parcel_save", req);
         });
      } else if (state == ParcelItem.SEALED) {
         int by = this.y0 + this.h0 - 28;
         boolean needCod = this.data.getInt("CodCnt") > 0 && !this.data.getBoolean("IsSender");
         String unsealLbl = needCod
            ? L.t("Оплатить ") + this.data.getString("CodText") + L.t(" и вскрыть")
            : L.t("Вскрыть пломбу и забрать вещи");
         this.button(unsealLbl, lx, by, 250, 20, () -> {
            ClientOffice.req("parcel_unseal", this.base());
         }).primary();
      }

      // Stamp placement controls (works in OPEN & SEALED states!)
      if (state != ParcelItem.BROKEN && !this.invStampModels.isEmpty() && this.placedStamps.size() < PostageStampService.MAX_STAMPS) {
         int sx = state == ParcelItem.OPEN ? rx : this.boxX;
         int sw = state == ParcelItem.OPEN ? colW - 76 : this.boxW;
         int sy = state == ParcelItem.OPEN ? this.y0 + this.h0 - 28 : this.boxY + this.boxH + 8;
         int btnX = sx;
         int btnW = sw;
         if (this.invStampModels.size() > 1) {
            this.button("◀", sx, sy, 18, 20, () -> {
               this.stampIdx = (this.stampIdx + this.invStampModels.size() - 1) % this.invStampModels.size();
               this.rebuildWidgets();
            });
            this.button("▶", sx + sw - 18, sy, 18, 20, () -> {
               this.stampIdx = (this.stampIdx + 1) % this.invStampModels.size();
               this.rebuildWidgets();
            });
            btnX = sx + 20;
            btnW = sw - 40;
         }
         PostageStampModel cur = this.invStampModels.get(this.stampIdx);
         String lbl = this.placingStamp ? L.t("Кликните по коробке") : "✉ " + L.t("Марка: ") + L.t(cur.name);
         this.button(Ui.ellipsize(this.font, lbl, btnW - 8), btnX, sy, btnW, 20, () -> {
            this.placingStamp = !this.placingStamp;
            if (this.placingStamp) {
               this.info(L.t("Кликните в любое место на коробке · ПКМ — отмена"));
            }
            this.rebuildWidgets();
         }).selected(this.placingStamp);
      }

      this.button(L.t("Закрыть"), this.x0 + this.w0 - 80, this.y0 + this.h0 - 28, 66, 20, this::onClose).ghost();
   }

   @Override
   public boolean mouseClicked(double mx, double my, int btn) {
      if (this.placingStamp && !this.invStampModels.isEmpty()) {
         if (btn == 1) {
            this.placingStamp = false;
            this.rebuildWidgets();
            return true;
         }
         if (btn == 0 && mx >= this.boxX && mx <= this.boxX + this.boxW && my >= this.boxY && my <= this.boxY + this.boxH) {
            float nx = (float)((mx - this.boxX) / this.boxW);
            float ny = (float)((my - this.boxY) / this.boxH);
            CompoundTag req = this.base();
            req.putInt("Slot", this.invStampSlots.get(this.stampIdx));
            req.putFloat("X", nx);
            req.putFloat("Y", ny);
            ClientOffice.req("pstamp_place_parcel", req);
            this.placingStamp = false;
            Sounds.play(Sounds.PAPER, 1.35F, 0.7F);
            return true;
         }
      }
      return super.mouseClicked(mx, my, btn);
   }

   private void renderParcelLid(GuiGraphics g, int state, int mx, int my) {
      int x = this.boxX, y = this.boxY, w = this.boxW, h = this.boxH;
      // Kraft cardboard lid surface
      g.fill(x, y, x + w, y + h, 0xFFB88B56);
      g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFFC49762);
      // Central kraft packing tape strip
      int midY = y + h / 2;
      g.fill(x + 2, midY - 6, x + w - 2, midY + 6, 0xFFD4AD76);
      g.fill(x + 2, midY, x + w - 2, midY + 1, 0xFF9C7242);
      // Hemp twine & colored wax seal when sealed
      if (state == ParcelItem.SEALED) {
         int midX = x + w / 2;
         g.fill(x + 2, midY - 2, x + w - 2, midY + 2, 0xFFD8C49C);
         g.fill(midX - 2, y + 2, midX + 2, y + h - 2, 0xFFD8C49C);
         int wc = 0xFF000000 | MailModel.WAX_RGB[Math.max(0, Math.min(MailModel.WAX_RGB.length - 1, this.wax))];
         g.fill(midX - 8, midY - 8, midX + 8, midY + 8, wc);
         Ui.outline(g, midX - 8, midY - 8, 16, 16, 0x55000000);
      }
      Ui.outline(g, x, y, w, h, this.placingStamp ? 0xFF6AD4FF : 0xFF5A4024);

      // Header label
      String hdr = L.t("Поверхность коробки (марок: ") + this.placedStamps.size() + "/" + PostageStampService.MAX_STAMPS + ")";
      g.drawString(this.font, hdr, x, y - 10, this.placingStamp ? 0xFF6AD4FF : -6253953, false);

      // Draw every placed stamp at its exact (x, y) coordinate!
      int scale = h >= 110 ? 2 : 1;
      int sw = PostageStampModel.W * scale;
      int sh = PostageStampModel.H * scale;
      for (PostageStampModel.Placed p : this.placedStamps) {
         int sx = x + Math.round(p.x * w) - sw / 2;
         int sy = y + Math.round(p.y * h) - sh / 2;
         PostageStampEditorScreen.drawStampMini(g, p.stamp, sx, sy, scale);
      }

      if (this.placedStamps.isEmpty() && !this.placingStamp) {
         g.drawCenteredString(this.font, L.t("Место для почтовых марок"), x + w / 2, y + h - 14, 0xAA4A331C);
      }

      // Live floating preview when choosing where to stick!
      if (this.placingStamp && !this.invStampModels.isEmpty()
            && mx >= x && mx <= x + w && my >= y && my <= y + h) {
         PostageStampEditorScreen.drawStampMini(g, this.invStampModels.get(this.stampIdx), mx - sw / 2, my - sh / 2, scale);
      }
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.renderBackground(g);
      int state = this.data.getInt("State");
      String title = state == ParcelItem.SEALED ? L.t("Запечатанная посылка")
         : (state == ParcelItem.BROKEN ? L.t("Вскрытая посылка") : L.t("Упаковка посылки"));
      Ui.card(g, this.font, this.x0, this.y0, this.w0, this.h0, title);

      int lx = this.x0 + 14;
      int colW = (this.w0 - 40) / 2;
      int rx = lx + colW + 12;
      int wCur = this.data.getInt("Weight");
      int wMax = Math.max(1, this.data.getInt("MaxWeight"));
      ListTag packed = this.data.getList("Packed", 10);

      if (state == ParcelItem.OPEN) {
         Ui.section(g, this.font, L.t("В коробке (") + packed.size() + "/" + this.data.getInt("MaxSlots") + ")", lx, this.y0 + 66, colW);
         Ui.section(g, this.font, L.t("Инвентарь (нажмите +)"), rx, this.y0 + 66, colW);

         int barY = Math.max(this.y0 + 188, this.y0 + this.h0 - 118);
         g.drawString(this.font, L.t("Вес посылки: ") + wCur + " / " + wMax, lx, barY, -3555408, false);
         g.fill(lx, barY + 11, lx + colW, barY + 16, 0xFF1A1816);
         int fillW = (int)((long)colW * Math.min(wCur, wMax) / wMax);
         int barCol = wCur > wMax * 3 / 4 ? -868018 : -10628481;
         g.fill(lx, barY + 11, lx + fillW, barY + 16, barCol);
         g.drawString(this.font, L.t("Наложенный платёж (COD, 0 = нет):"), lx, this.y0 + this.h0 - 101, -3555408, false);
         g.drawCenteredString(this.font, String.valueOf(this.codCnt), lx + colW - 36, this.y0 + this.h0 - 85, 0xFFFFD666);

         if (packed.isEmpty()) {
            g.drawString(this.font, L.t("Коробка пуста."), lx + 2, this.y0 + 86, -6253953, false);
         } else {
            int py = this.y0 + 82;
            for (int i = 0; i < packed.size() && i < 6; i++) {
               CompoundTag e = packed.getCompound(i);
               String s = L.t(e.getString("Name")) + " ×" + e.getInt("Count") + " (" + e.getInt("Weight") + ")";
               g.drawString(this.font, Ui.ellipsize(this.font, s, colW - 28), lx + 2, py + 4, -1183755, false);
               py += 19;
            }
         }

         ListTag inv = this.data.getList("Inv", 10);
         int visInv = Math.max(2, Math.min(5, (this.boxY - 16 - (this.y0 + 82)) / 19));
         if (inv.isEmpty()) {
            g.drawString(this.font, L.t("Нет предметов для упаковки."), rx + 2, this.y0 + 86, -6253953, false);
         } else {
            int iy = this.y0 + 82;
            for (int i = 0; i < visInv && i + this.invScroll < inv.size(); i++) {
               CompoundTag e = inv.getCompound(i + this.invScroll);
               String s = L.t(e.getString("Name")) + " ×" + e.getInt("Count") + " [" + e.getInt("Weight") + "]";
               g.drawString(this.font, Ui.ellipsize(this.font, s, colW - 28), rx + 2, iy + 4, -3555408, false);
               iy += 19;
            }
         }

         Ui.label(g, this.font, L.t("Цвет сургучной пломбы (нужен 1 сургуч)"), lx, this.y0 + this.h0 - 70);
      } else {
         int y = this.y0 + 34;
         boolean intact = this.data.getBoolean("Intact");
         String pill = state == ParcelItem.SEALED
            ? (intact ? L.t("Пломба цела") : L.t("ПЛОМБА ПОВРЕЖДЕНА / ПОДДЕЛКА"))
            : L.t("Пломба сломана (вскрыто)");
         int pillCol = state == ParcelItem.SEALED ? (intact ? -10628481 : -1088669) : -868018;
         Ui.pill(g, this.font, pill, lx, y, pillCol);
         y += 24;

         g.drawString(this.font, L.t("Отправитель: ") + this.data.getString("From"), lx, y, -3555408, false);
         y += 14;
         g.drawString(this.font, L.t("Получатель: ") + this.data.getString("To"), lx, y, -3555408, false);
         y += 14;
         g.drawString(this.font, L.t("Запечатал: ") + this.data.getString("Sealer") + " · " + this.data.getString("SealDate"), lx, y, -6253953, false);
         y += 14;
         if (state == ParcelItem.BROKEN) {
            g.drawString(this.font, L.t("Вскрыл: ") + this.data.getString("BrokenBy") + " · " + this.data.getString("BrokenDate"), lx, y, -868018, false);
            y += 14;
         }
         String noteStr = this.data.getString("Note");
         if (!noteStr.isEmpty()) {
            y += 4;
            g.drawString(this.font, L.t("Опись: ") + "«" + noteStr + "»", lx, y, -1183755, false);
            y += 14;
         }
         if (this.data.getInt("CodCnt") > 0) {
            g.drawString(this.font, "💰 " + L.t("Наложенный платёж (COD): ") + this.data.getString("CodText"), lx, y, 0xFFFFC840, false);
            y += 14;
         }

         y = Math.max(y + 8, this.y0 + 184);
         Ui.section(g, this.font, L.t("Содержимое посылки (") + packed.size() + " · " + L.t("вес ") + wCur + "/" + wMax + ")", lx, y, this.w0 - 28);
         y += 16;
         if (packed.isEmpty()) {
            g.drawString(this.font, L.t("Коробка пуста — вещи уже извлечены."), lx + 2, y, -6253953, false);
         } else {
            for (int i = 0; i < packed.size() && i < 6; i++) {
               CompoundTag e = packed.getCompound(i);
               String s = "• " + L.t(e.getString("Name")) + " ×" + e.getInt("Count");
               g.drawString(this.font, s, lx + 4, y, -1183755, false);
               y += 13;
            }
         }
      }

      // Render interactive parcel lid with placed stamps!
      this.renderParcelLid(g, state, mx, my);

      super.render(g, mx, my, pt);
      this.renderToast(g);

      if (state == ParcelItem.OPEN) {
         int wy = this.y0 + this.h0 - 58;
         for (int i = 0; i < MailModel.WAX_RGB.length; i++) {
            g.fill(lx + i * 22 + 3, wy + 3, lx + i * 22 + 15, wy + 13, 0xFF000000 | MailModel.WAX_RGB[i]);
         }
      }
   }
}
