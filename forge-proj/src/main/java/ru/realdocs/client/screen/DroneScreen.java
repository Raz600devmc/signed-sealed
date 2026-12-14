package ru.realdocs.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import ru.realdocs.L;
import ru.realdocs.client.ClientOffice;
import ru.realdocs.client.ui.NameField;
import ru.realdocs.client.ui.Ui;
import ru.realdocs.client.ui.UiScreen;

/** Control & dispatch GUI for a deployed Courier Drone (Player delivery OR physical 3D flight to a 2x2 Parcel Locker!). */
public final class DroneScreen extends UiScreen {
   private CompoundTag data;
   /** 0 = deliver to player, 1 = fly directly to a 2x2 Parcel Locker (Postamat). */
   private int mode;
   private String playerTarget = "";
   private String lockerCode = "";
   private String lockerRecipient = "";
   private int lockerScroll;
   private int x0;
   private int y0;
   private int w0;
   private int h0;

   public DroneScreen(CompoundTag t) {
      super(Component.literal(L.t("Курьер-дрон")));
      this.apply(t, true);
   }

   public void update(CompoundTag t) {
      this.apply(t, false);
      this.rebuildWidgets();
   }

   private void apply(CompoundTag t, boolean initial) {
      this.data = t;
      String rawTarget = t.getString("Target");
      String rawRec = t.getString("Recipient");
      if (initial) {
         if (rawTarget.startsWith("#")) {
            this.mode = 1;
            this.lockerCode = rawTarget.substring(1).trim();
            this.lockerRecipient = rawRec;
            this.playerTarget = rawRec;
         } else {
            this.mode = 0;
            this.playerTarget = rawTarget;
            this.lockerRecipient = !rawRec.isBlank() ? rawRec : rawTarget;
         }
      } else {
         if (!rawRec.isBlank() && this.lockerRecipient.isBlank()) {
            this.lockerRecipient = rawRec;
         }
         if (!rawTarget.isBlank() && !rawTarget.startsWith("#") && this.playerTarget.isBlank()) {
            this.playerTarget = rawTarget;
         }
      }
      if (this.lockerCode.isBlank()) {
         ListTag lockers = this.data.getList("Lockers", 10);
         if (!lockers.isEmpty()) {
            // Auto-select nearest locker by distance
            int bestIdx = 0;
            int bestDist = Integer.MAX_VALUE;
            for (int i = 0; i < lockers.size(); i++) {
               int d = lockers.getCompound(i).getInt("Dist");
               if (d < bestDist) {
                  bestDist = d;
                  bestIdx = i;
               }
            }
            this.lockerCode = lockers.getCompound(bestIdx).getString("Code");
         }
      }
   }

   private CompoundTag base() {
      CompoundTag t = new CompoundTag();
      t.putInt("EntityId", this.data.getInt("EntityId"));
      return t;
   }

   @Override
   protected void init() {
      this.w0 = Math.min(500, this.width - 20);
      this.h0 = Math.min(314, this.height - 16);
      this.x0 = (this.width - this.w0) / 2;
      this.y0 = (this.height - this.h0) / 2;

      int lx = this.x0 + 14;
      int lw = (this.w0 - 38) / 2;
      int rx = lx + lw + 10;
      int rw = this.w0 - 28 - lw - 10;

      // Destination mode toggle: Player vs Parcel Locker
      int mw = (lw - 4) / 2;
      this.button("👤 " + L.t("Игроку"), lx, this.y0 + 30, mw, 20, () -> {
         this.mode = 0;
         this.rebuildWidgets();
      }).selected(this.mode == 0);
      this.button("📮 " + L.t("В почтомат"), lx + mw + 4, this.y0 + 30, lw - mw - 4, 20, () -> {
         this.mode = 1;
         this.rebuildWidgets();
      }).selected(this.mode == 1);

      boolean hasCargo = this.data.getBoolean("HasCargo");

      if (this.mode == 0) {
         NameField nf = this.nameField(lx, this.y0 + 68, lw, L.t("Ник получателя"), this.playerTarget, 32, v -> this.playerTarget = v, false, false);
         nf.label(L.t("Получатель"));
         if (hasCargo) {
            this.button(L.t("Выгрузить груз"), lx, this.y0 + 138, lw, 18, () -> ClientOffice.req("drone_unload", this.base()));
         }
      } else {
         NameField nf = this.nameField(lx, this.y0 + 102, lw, L.t("Ник (для ПИН и паспорта)"), this.lockerRecipient, 32, v -> this.lockerRecipient = v, false, false);
         nf.label(L.t("Получатель (необяз.)"));
         if (hasCargo) {
            this.button(L.t("Выгрузить груз"), lx, this.y0 + 172, lw, 18, () -> ClientOffice.req("drone_unload", this.base()));
         }
      }

      String launchLbl = this.mode == 1 ? ("✈ " + L.t("Отправить в почтомат")) : ("✈ " + L.t("Запустить доставку"));
      this.button(launchLbl, lx, this.y0 + 204, lw, 22, () -> {
         CompoundTag t = this.base();
         t.putInt("Mode", this.mode);
         if (this.mode == 1) {
            t.putString("Target", this.lockerCode.isBlank() ? "" : ("#" + this.lockerCode));
            t.putString("Recipient", this.lockerRecipient);
         } else {
            t.putString("Target", this.playerTarget);
            t.putString("Recipient", this.playerTarget);
         }
         ClientOffice.req("drone_launch", t);
         this.onClose();
      }).primary().enabled(hasCargo && (this.mode == 0 ? !this.playerTarget.isBlank() : !this.lockerCode.isBlank()));

      this.button(L.t("Забрать дрон в инвентарь"), lx, this.y0 + 232, lw, 18, () -> {
         ClientOffice.req("drone_pickup", this.base());
         this.onClose();
      });

      // Right panel
      ListTag inv = this.data.getList("Inv", 10);
      if (this.mode == 1) {
         ListTag lockers = this.data.getList("Lockers", 10);
         int maxLockers = 4;
         int maxScroll = Math.max(0, lockers.size() - maxLockers);
         if (this.lockerScroll > maxScroll) this.lockerScroll = maxScroll;
         if (lockers.size() > maxLockers) {
            this.button("▲", rx + rw - 38, this.y0 + 32, 16, 14, () -> {
               this.lockerScroll = Math.max(0, this.lockerScroll - 1);
               this.rebuildWidgets();
            }).enabled(this.lockerScroll > 0);
            this.button("▼", rx + rw - 20, this.y0 + 32, 16, 14, () -> {
               this.lockerScroll = Math.min(maxScroll, this.lockerScroll + 1);
               this.rebuildWidgets();
            }).enabled(this.lockerScroll < maxScroll);
         }
         int ly = this.y0 + 50;
         for (int i = this.lockerScroll; i < Math.min(lockers.size(), this.lockerScroll + maxLockers); i++) {
            CompoundTag lt = lockers.getCompound(i);
            String code = lt.getString("Code");
            int free = lt.getInt("Free");
            int dist = lt.getInt("Dist");
            String lbl = "#" + code + "  (" + free + "/12 · " + dist + "м)";
            this.button(Ui.ellipsize(this.font, lbl, rw - 16), rx + 4, ly, rw - 8, 19, () -> {
               this.lockerCode = code;
               this.rebuildWidgets();
            }).selected(code.equalsIgnoreCase(this.lockerCode));
            ly += 22;
         }

         int iy = this.y0 + 168;
         int maxInv = Math.min(inv.size(), Math.max(1, (this.y0 + this.h0 - 38 - iy) / 21));
         for (int i = 0; i < maxInv; i++) {
            CompoundTag e = inv.getCompound(i);
            int slot = e.getInt("Slot");
            String name = L.t(e.getString("Name"));
            this.button("+ " + Ui.ellipsize(this.font, name, rw - 24), rx + 4, iy, rw - 8, 18, () -> {
               CompoundTag t = this.base();
               t.putInt("Slot", slot);
               ClientOffice.req("drone_load", t);
            });
            iy += 21;
         }
      } else {
         int iy = this.y0 + 50;
         int maxInv = Math.min(inv.size(), Math.max(1, (this.y0 + this.h0 - 38 - iy) / 21));
         for (int i = 0; i < maxInv; i++) {
            CompoundTag e = inv.getCompound(i);
            int slot = e.getInt("Slot");
            String name = L.t(e.getString("Name"));
            this.button("+ " + Ui.ellipsize(this.font, name, rw - 24), rx + 4, iy, rw - 8, 18, () -> {
               CompoundTag t = this.base();
               t.putInt("Slot", slot);
               ClientOffice.req("drone_load", t);
            });
            iy += 21;
         }
      }

      this.button(L.t("Закрыть"), this.x0 + this.w0 - 94, this.y0 + this.h0 - 26, 80, 18, this::onClose).ghost();
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.renderBackground(g);
      Ui.card(g, this.font, this.x0, this.y0, this.w0, this.h0, "✈ " + L.t("Курьер-дрон · Экспресс-доставка"));

      int lx = this.x0 + 14;
      int lw = (this.w0 - 38) / 2;
      int rx = lx + lw + 10;
      int rw = this.w0 - 28 - lw - 10;

      boolean hasCargo = this.data.getBoolean("HasCargo");
      String cargoName = hasCargo ? L.t(this.data.getString("CargoName")) : L.t("Пусто — выберите справа");

      if (this.mode == 1) {
         // Selected locker badge
         g.fill(lx, this.y0 + 56, lx + lw, this.y0 + 84, 0xFF141B24);
         Ui.outline(g, lx, this.y0 + 56, lw, 28, this.lockerCode.isBlank() ? 0xFF554422 : 0xFF3E78B8);
         g.drawString(this.font, L.t("Адрес почтомата:"), lx + 6, this.y0 + 60, -6253953, false);
         String addr = this.lockerCode.isBlank() ? L.t("Выберите справа →") : ("#" + this.lockerCode);
         g.drawString(this.font, Ui.ellipsize(this.font, addr, lw - 12), lx + 6, this.y0 + 71, this.lockerCode.isBlank() ? 0xFFE3B35A : 0xFF6CF4A4, false);

         // Cargo box
         g.fill(lx, this.y0 + 132, lx + lw, this.y0 + 166, 0xFF14171D);
         Ui.outline(g, lx, this.y0 + 132, lw, 34, 0xFF333844);
         g.drawString(this.font, L.t("Груз на подвесе:"), lx + 6, this.y0 + 137, -6253953, false);
         g.drawString(this.font, Ui.ellipsize(this.font, cargoName, lw - 12), lx + 6, this.y0 + 151, hasCargo ? 0xFF7CE88C : 0xFFE3B35A, false);

         g.drawString(this.font, L.t("Дрон прилетит прямо к почтомату,"), lx, this.y0 + 260, -6253953, false);
         g.drawString(this.font, L.t("загрузит ячейку и вышлет ПИН-код."), lx, this.y0 + 272, -6253953, false);

         // Top-right: Parcel Lockers box
         g.fill(rx, this.y0 + 30, rx + rw, this.y0 + 144, 0xFF14171D);
         Ui.outline(g, rx, this.y0 + 30, rw, 114, 0xFF333844);
         g.drawString(this.font, L.t("Почтоматы мира:"), rx + 6, this.y0 + 35, 0xFFFFD666, false);
         if (this.data.getList("Lockers", 10).isEmpty()) {
            g.drawString(this.font, L.t("Почтоматов пока нет"), rx + 6, this.y0 + 58, -6253953, false);
            g.drawString(this.font, L.t("Поставьте блок Почтомата."), rx + 6, this.y0 + 72, -6253953, false);
         }

         // Bottom-right: Cargo inventory box
         g.fill(rx, this.y0 + 150, rx + rw, this.y0 + this.h0 - 34, 0xFF14171D);
         Ui.outline(g, rx, this.y0 + 150, rw, this.h0 - 184, 0xFF333844);
         g.drawString(this.font, L.t("Почт. груз в инвентаре:"), rx + 6, this.y0 + 155, -2641559, false);
         if (this.data.getList("Inv", 10).isEmpty()) {
            g.drawString(this.font, L.t("Нет посылок / писем"), rx + 6, this.y0 + 174, -6253953, false);
         }
      } else {
         g.fill(lx, this.y0 + 98, lx + lw, this.y0 + 132, 0xFF14171D);
         Ui.outline(g, lx, this.y0 + 98, lw, 34, 0xFF333844);
         g.drawString(this.font, L.t("Груз на подвесе:"), lx + 6, this.y0 + 103, -6253953, false);
         g.drawString(this.font, Ui.ellipsize(this.font, cargoName, lw - 12), lx + 6, this.y0 + 117, hasCargo ? 0xFF7CE88C : 0xFFE3B35A, false);

         g.drawString(this.font, L.t("Если игрок в сети — дрон прилетит"), lx, this.y0 + 260, -6253953, false);
         g.drawString(this.font, L.t("прямо к нему. Если оффлайн — в ящик."), lx, this.y0 + 272, -6253953, false);

         g.fill(rx, this.y0 + 30, rx + rw, this.y0 + this.h0 - 34, 0xFF14171D);
         Ui.outline(g, rx, this.y0 + 30, rw, this.h0 - 64, 0xFF333844);
         g.drawString(this.font, L.t("Почт. груз в инвентаре:"), rx + 6, this.y0 + 36, -2641559, false);
         if (this.data.getList("Inv", 10).isEmpty()) {
            g.drawString(this.font, L.t("Нет посылок / писем"), rx + 6, this.y0 + 56, -6253953, false);
         }
      }

      super.render(g, mx, my, pt);
   }
}
