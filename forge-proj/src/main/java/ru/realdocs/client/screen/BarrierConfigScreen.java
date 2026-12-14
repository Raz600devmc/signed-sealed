package ru.realdocs.client.screen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import ru.realdocs.L;
import ru.realdocs.blockentity.ReaderBE;
import ru.realdocs.client.ClientOffice;
import ru.realdocs.client.ui.Ui;
import ru.realdocs.client.ui.UiField;
import ru.realdocs.client.ui.UiScreen;

/** Configuration screen for a Barrier Gate (boom length, vehicle inspection, contraband list, log). */
public final class BarrierConfigScreen extends UiScreen {
   private final long pos;
   private int armLen;
   private int openTime;
   private int kinds;
   private String filter;
   private boolean holderOnly;
   private boolean autoScan;
   private boolean vehiclesOnly;
   private boolean checkContraband;
   private String contraband;
   private boolean alarmOnDeny;
   private String label;
   private String feeItem;
   private int feeCnt;
   private int vault;
   private String vaultText;
   private final int passes;
   private final List<String> log = new ArrayList<>();

   private int x0;
   private int y0;
   private int w0;
   private int h0;

   public BarrierConfigScreen(CompoundTag t) {
      super(Component.literal(L.t("Настройка шлагбаума")));
      this.pos = t.getLong("Pos");
      this.armLen = Math.max(2, Math.min(5, t.getInt("ArmLen")));
      this.openTime = Math.max(2, Math.min(30, t.getInt("OpenTime")));
      this.kinds = t.getInt("Kinds") & 15;
      if (this.kinds == 0) this.kinds = 15;
      this.filter = t.getString("Filter");
      this.holderOnly = t.getBoolean("HolderOnly");
      this.autoScan = t.getBoolean("AutoScan");
      this.vehiclesOnly = t.getBoolean("VehiclesOnly");
      this.checkContraband = t.getBoolean("CheckContraband");
      this.contraband = t.getString("Contraband");
      this.alarmOnDeny = t.getBoolean("AlarmOnDeny");
      this.label = t.getString("Label");
      this.feeItem = t.contains("FeeItem") ? t.getString("FeeItem") : "minecraft:emerald";
      this.feeCnt = t.getInt("FeeCnt");
      this.vault = t.getInt("Vault");
      this.vaultText = t.getString("VaultText");
      this.passes = t.getInt("Passes");
      ListTag l = t.getList("Log", 8);
      for (int i = 0; i < l.size(); i++) {
         this.log.add(l.getString(i));
      }
   }

   @Override
   protected void init() {
      this.w0 = Math.min(540, this.width - 24);
      this.h0 = Math.min(336, this.height - 16);
      this.x0 = (this.width - this.w0) / 2;
      this.y0 = (this.height - this.h0) / 2;

      int lx = this.x0 + 14;
      int lw = (this.w0 - 40) / 2;
      int rx = lx + lw + 12;
      int rw = this.w0 - 28 - lw - 12;

      int y = this.y0 + 36;
      int hw = (lw - 6) / 2;
      this.button(L.t("Стрела: ") + this.armLen + " " + L.t("бл."), lx, y, hw, 18, () -> {
         this.armLen = this.armLen >= 5 ? 2 : this.armLen + 1;
         this.rebuildWidgets();
      });
      this.button(L.t("Открыт: ") + this.openTime + L.t(" с"), lx + hw + 6, y, lw - hw - 6, 18, () -> {
         this.openTime = this.openTime >= 20 ? 3 : this.openTime + 3;
         this.rebuildWidgets();
      });
      y += 26;

      for (int i = 0; i < 4; i++) {
         int bit = 1 << i;
         boolean on = (this.kinds & bit) != 0;
         int bx = lx + (i % 2) * (hw + 6);
         int by = y + (i / 2) * 20;
         this.button((on ? "☑ " : "☐ ") + L.t(ReaderBE.KIND_NAMES[i]), bx, by, hw, 18, () -> {
            int next = this.kinds ^ bit;
            if (next != 0) {
               this.kinds = next;
               this.rebuildWidgets();
            }
         }).selected(on);
      }
      y += 46;

      this.button((this.autoScan ? "☑ " : "☐ ") + L.t("Авто-проверка транспорта"), lx, y, lw, 18, () -> {
         this.autoScan = !this.autoScan;
         this.rebuildWidgets();
      }).selected(this.autoScan);
      y += 22;
      this.button((this.vehiclesOnly ? "☑ " : "☐ ") + L.t("Только транспорт (авто/лошади)"), lx, y, lw, 18, () -> {
         this.vehiclesOnly = !this.vehiclesOnly;
         this.rebuildWidgets();
      }).selected(this.vehiclesOnly);
      y += 22;
      this.button((this.checkContraband ? "☑ " : "☐ ") + L.t("Досмотр багажника и инвентаря"), lx, y, lw, 18, () -> {
         this.checkContraband = !this.checkContraband;
         this.rebuildWidgets();
      }).selected(this.checkContraband);
      y += 22;
      this.button((this.holderOnly ? "☑ " : "☐ ") + L.t("Только владелец документа"), lx, y, lw, 18, () -> {
         this.holderOnly = !this.holderOnly;
         this.rebuildWidgets();
      }).selected(this.holderOnly);
      y += 22;
      this.button((this.alarmOnDeny ? "☑ " : "☐ ") + L.t("Сирена при подделке/контрабанде"), lx, y, lw, 18, () -> {
         this.alarmOnDeny = !this.alarmOnDeny;
         this.rebuildWidgets();
      }).selected(this.alarmOnDeny);

      UiField fFilter = this.field(rx, this.y0 + 42, rw, L.t("Организация / зона"), this.filter, 48, v -> this.filter = v);
      fFilter.label(L.t("Фильтр организации / зоны"));

      UiField fContra = this.field(rx, this.y0 + 76, rw, "tnt,gunpowder,sword,gun...", this.contraband, 240, v -> this.contraband = v);
      fContra.label(L.t("Контрабанда (ID/слова через запятую)"));

      UiField fLabel = this.field(rx, this.y0 + 110, rw, L.t("Пост №1"), this.label, 40, v -> this.label = v);
      fLabel.label(L.t("Подпись поста"));

      UiField fFee = this.field(rx, this.y0 + 144, rw - 76, "minecraft:emerald", this.feeItem, 64, v -> this.feeItem = v);
      fFee.label(L.t("Пошлина за проезд (0 = бесплатно)"));
      this.button("−", rx + rw - 72, this.y0 + 144, 20, 18, () -> {
         this.feeCnt = Math.max(0, this.feeCnt - 1);
         this.rebuildWidgets();
      });
      this.button("+", rx + rw - 20, this.y0 + 144, 20, 18, () -> {
         this.feeCnt = Math.min(64, this.feeCnt + 1);
         this.rebuildWidgets();
      });

      int by = this.y0 + this.h0 - 28;
      this.button(L.t("Сохранить"), this.x0 + 14, by, 108, 20, () -> {
         CompoundTag t = new CompoundTag();
         t.putLong("Pos", this.pos);
         t.putInt("ArmLen", this.armLen);
         t.putInt("OpenTime", this.openTime);
         t.putInt("Kinds", this.kinds);
         t.putString("Filter", this.filter);
         t.putBoolean("HolderOnly", this.holderOnly);
         t.putBoolean("AutoScan", this.autoScan);
         t.putBoolean("VehiclesOnly", this.vehiclesOnly);
         t.putBoolean("CheckContraband", this.checkContraband);
         t.putString("Contraband", this.contraband);
         t.putBoolean("AlarmOnDeny", this.alarmOnDeny);
         t.putString("Label", this.label);
         t.putString("FeeItem", this.feeItem);
         t.putInt("FeeCnt", this.feeCnt);
         ClientOffice.req("barrier_save", t);
         this.onClose();
      }).primary();
      this.button(L.t("Открыть / Закрыть"), this.x0 + 126, by, 118, 20, () -> {
         CompoundTag t = new CompoundTag();
         t.putLong("Pos", this.pos);
         ClientOffice.req("barrier_toggle", t);
      });
      this.button(L.t("Касса: ") + (this.vault > 0 ? this.vaultText : "0"), this.x0 + 248, by, 130, 20, () -> {
         CompoundTag t = new CompoundTag();
         t.putLong("Pos", this.pos);
         ClientOffice.req("barrier_collect", t);
      }).enabled(this.vault > 0);
      this.button(L.t("Закрыть"), this.x0 + this.w0 - 84, by, 70, 20, this::onClose).ghost();
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.renderBackground(g);
      Ui.card(g, this.font, this.x0, this.y0, this.w0, this.h0, L.t("Шлагбаум КПП") + (this.label.isBlank() ? "" : " · " + this.label));

      int lx = this.x0 + 14;
      int lw = (this.w0 - 40) / 2;
      int rx = lx + lw + 12;
      int rw = this.w0 - 28 - lw - 12;

      g.drawCenteredString(this.font, String.valueOf(this.feeCnt), rx + rw - 36, this.y0 + 149, 0xFFFFD666);

      int logY = this.y0 + 170;
      int logH = this.h0 - 206;
      g.fill(rx, logY, rx + rw, logY + logH, 0xFF14171D);
      Ui.outline(g, rx, logY, rw, logH, 0xFF333844);
      g.drawString(this.font, L.t("Журнал проездов (") + this.passes + ")", rx + 6, logY + 5, -2641559, false);
      int rowY = logY + 18;
      int maxRows = Math.max(1, (logH - 22) / 11);
      int start = Math.max(0, this.log.size() - maxRows);
      if (this.log.isEmpty()) {
         g.drawString(this.font, L.t("Проездов пока нет"), rx + 6, rowY, -6253953, false);
      } else {
         for (int i = this.log.size() - 1; i >= start; i--) {
            String line = L.t(this.log.get(i));
            int col = line.contains("✔") ? 0xFF67D47B : 0xFFE36B6B;
            g.drawString(this.font, Ui.ellipsize(this.font, line, rw - 12), rx + 6, rowY, col, false);
            rowY += 11;
         }
      }

      super.render(g, mx, my, pt);
   }
}
