package ru.realdocs.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import ru.realdocs.L;
import ru.realdocs.client.ClientOffice;
import ru.realdocs.client.ui.Ui;
import ru.realdocs.client.ui.UiField;
import ru.realdocs.client.ui.UiScreen;

/** Management GUI for the Street Press Stand (Newsstand): price, vault collection, unlimited toggle. */
public final class NewsstandScreen extends UiScreen {
   private CompoundTag data;
   private String priceItem;
   private int priceCnt;
   private boolean unlimited;
   private String members;
   private int x0, y0, w0, h0;

   public NewsstandScreen(CompoundTag t) {
      super(Component.literal(L.t("Киоск прессы")));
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
      this.priceItem = t.getString("PriceItem");
      this.priceCnt = t.getInt("PriceCnt");
      this.unlimited = t.getBoolean("Unlim");
      this.members = t.getString("Members");
   }

   private CompoundTag base() {
      CompoundTag t = new CompoundTag();
      t.putLong("Pos", this.data.getLong("Pos"));
      return t;
   }

   @Override
   protected void init() {
      this.w0 = Math.min(390, this.width - 20);
      this.h0 = Math.min(260, this.height - 20);
      this.x0 = (this.width - this.w0) / 2;
      this.y0 = (this.height - this.h0) / 2;
      int x = this.x0 + 14;
      int w = this.w0 - 28;

      this.field(x, this.y0 + 78, w, "minecraft:emerald", this.priceItem, 64, v -> this.priceItem = v);

      this.button("−", x, this.y0 + 104, 22, 18, () -> {
         this.priceCnt = Math.max(0, this.priceCnt - 1);
         this.rebuildWidgets();
      });
      this.button("+", x + 68, this.y0 + 104, 22, 18, () -> {
         this.priceCnt = Math.min(64, this.priceCnt + 1);
         this.rebuildWidgets();
      });
      if (this.data.getBoolean("CanUnlim")) {
         this.button(this.unlimited ? L.t("Тираж: ∞") : L.t("Тираж: со склада"), x + 102, this.y0 + 104, w - 102, 18, () -> {
            this.unlimited = !this.unlimited;
            this.rebuildWidgets();
         }).selected(this.unlimited);
      }

      if (this.data.getBoolean("IsOwner")) {
         this.field(x, this.y0 + 142, w, L.t("Редакторы / @организации"), this.members, 160, v -> this.members = v);
      }

      int by = this.y0 + 174;
      this.button(L.t("Забрать выручку"), x, by, 140, 20, () -> ClientOffice.req("news_collect", this.base()))
         .primary().enabled(this.data.getInt("Vault") > 0);
      this.button(L.t("Забрать тираж"), x + 146, by, 118, 20, () -> ClientOffice.req("news_clear", this.base()))
         .enabled(!this.data.getString("Edition").isEmpty());

      this.button(L.t("Сохранить"), x, this.y0 + this.h0 - 30, 120, 20, () -> {
         CompoundTag req = this.base();
         req.putString("PriceItem", this.priceItem);
         req.putInt("PriceCnt", this.priceCnt);
         req.putBoolean("Unlim", this.unlimited);
         req.putString("Members", this.members);
         ClientOffice.req("news_save", req);
      }).primary();
      this.button(L.t("Закрыть"), this.x0 + this.w0 - 80, this.y0 + this.h0 - 30, 66, 20, this::onClose).ghost();
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.renderBackground(g);
      Ui.card(g, this.font, this.x0, this.y0, this.w0, this.h0, L.t("Киоск прессы"));
      int x = this.x0 + 14;
      String ed = this.data.getString("Edition");
      String st = this.data.getBoolean("Unlim") ? "∞" : String.valueOf(this.data.getInt("Stock"));
      g.drawString(this.font, L.t("Выпуск: ") + (ed.isEmpty() ? L.t("пусто (ПКМ с газетой для загрузки)") : ed), x, this.y0 + 30, 0xFFE8EEF6, false);
      g.drawString(this.font, L.t("Остаток: ") + st + "  ·  " + L.t("Продано: ") + this.data.getInt("Sold")
         + "  ·  " + L.t("Касса: ") + this.data.getString("VaultText"), x, this.y0 + 44, 0xFF7BE89A, false);
      g.drawString(this.font, L.t("Цена за экземпляр (ID предмета и количество, 0 = бесплатно):"), x, this.y0 + 66, 0xFFB8C2D0, false);
      g.drawString(this.font, String.valueOf(this.priceCnt), x + 42, this.y0 + 109, 0xFFFFD666, false);
      if (this.data.getBoolean("IsOwner")) {
         g.drawString(this.font, L.t("Доступ к пополнению и кассе:"), x, this.y0 + 130, 0xFFB8C2D0, false);
      }
      super.render(g, mx, my, pt);
   }
}
