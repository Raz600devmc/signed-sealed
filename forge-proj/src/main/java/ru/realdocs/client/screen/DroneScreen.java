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

/** Control & dispatch GUI for a deployed Courier Drone. */
public final class DroneScreen extends UiScreen {
   private CompoundTag data;
   private String target;
   private int x0;
   private int y0;
   private int w0;
   private int h0;

   public DroneScreen(CompoundTag t) {
      super(Component.literal(L.t("Курьер-дрон")));
      this.apply(t);
   }

   public void update(CompoundTag t) {
      this.apply(t);
      this.rebuildWidgets();
   }

   private void apply(CompoundTag t) {
      this.data = t;
      this.target = t.getString("Target");
   }

   private CompoundTag base() {
      CompoundTag t = new CompoundTag();
      t.putInt("EntityId", this.data.getInt("EntityId"));
      return t;
   }

   @Override
   protected void init() {
      this.w0 = Math.min(460, this.width - 24);
      this.h0 = Math.min(280, this.height - 20);
      this.x0 = (this.width - this.w0) / 2;
      this.y0 = (this.height - this.h0) / 2;

      int lx = this.x0 + 14;
      int lw = (this.w0 - 38) / 2;
      int rx = lx + lw + 10;
      int rw = this.w0 - 28 - lw - 10;

      NameField nf = this.nameField(lx, this.y0 + 44, lw, L.t("Ник получателя"), this.target, 32, v -> this.target = v, false, false);
      nf.label(L.t("Получатель"));

      boolean hasCargo = this.data.getBoolean("HasCargo");
      if (hasCargo) {
         this.button(L.t("Выгрузить груз"), lx, this.y0 + 114, lw, 18, () -> ClientOffice.req("drone_unload", this.base()));
      }

      this.button("✈ " + L.t("Запустить доставку"), lx, this.y0 + 146, lw, 22, () -> {
         CompoundTag t = this.base();
         t.putString("Target", this.target);
         ClientOffice.req("drone_launch", t);
         this.onClose();
      }).primary();

      this.button(L.t("Забрать дрон в инвентарь"), lx, this.y0 + 174, lw, 18, () -> {
         ClientOffice.req("drone_pickup", this.base());
         this.onClose();
      });

      ListTag inv = this.data.getList("Inv", 10);
      int y = this.y0 + 52;
      int max = Math.min(inv.size(), Math.max(1, (this.h0 - 94) / 21));
      for (int i = 0; i < max; i++) {
         CompoundTag e = inv.getCompound(i);
         int slot = e.getInt("Slot");
         String name = L.t(e.getString("Name"));
         this.button("+ " + Ui.ellipsize(this.font, name, rw - 24), rx + 4, y, rw - 8, 18, () -> {
            CompoundTag t = this.base();
            t.putInt("Slot", slot);
            ClientOffice.req("drone_load", t);
         });
         y += 21;
      }

      this.button(L.t("Закрыть"), this.x0 + this.w0 - 94, this.y0 + this.h0 - 28, 80, 20, this::onClose).ghost();
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.renderBackground(g);
      Ui.card(g, this.font, this.x0, this.y0, this.w0, this.h0, "✈ " + L.t("Курьер-дрон · Экспресс-доставка"));

      int lx = this.x0 + 14;
      int lw = (this.w0 - 38) / 2;
      int rx = lx + lw + 10;
      int rw = this.w0 - 28 - lw - 10;

      g.fill(lx, this.y0 + 72, lx + lw, this.y0 + 106, 0xFF14171D);
      Ui.outline(g, lx, this.y0 + 72, lw, 34, 0xFF333844);
      g.drawString(this.font, L.t("Груз на подвесе:"), lx + 6, this.y0 + 77, -6253953, false);
      boolean hasCargo = this.data.getBoolean("HasCargo");
      String cargoName = hasCargo ? L.t(this.data.getString("CargoName")) : L.t("Пусто — выберите справа");
      g.drawString(this.font, Ui.ellipsize(this.font, cargoName, lw - 12), lx + 6, this.y0 + 91, hasCargo ? 0xFF7CE88C : 0xFFE3B35A, false);

      g.drawString(this.font, L.t("Если игрок в сети — дрон прилетит"), lx, this.y0 + 204, -6253953, false);
      g.drawString(this.font, L.t("прямо к нему. Если оффлайн — в ящик."), lx, this.y0 + 216, -6253953, false);

      g.fill(rx, this.y0 + 34, rx + rw, this.y0 + this.h0 - 38, 0xFF14171D);
      Ui.outline(g, rx, this.y0 + 34, rw, this.h0 - 72, 0xFF333844);
      g.drawString(this.font, L.t("Письма и посылки:"), rx + 6, this.y0 + 39, -2641559, false);
      if (this.data.getList("Inv", 10).isEmpty()) {
         g.drawString(this.font, L.t("Нет писем или посылок"), rx + 6, this.y0 + 58, -6253953, false);
      }

      super.render(g, mx, my, pt);
   }
}
