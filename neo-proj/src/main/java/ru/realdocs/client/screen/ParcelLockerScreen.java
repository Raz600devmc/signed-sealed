package ru.realdocs.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import ru.realdocs.L;
import ru.realdocs.client.ClientOffice;
import ru.realdocs.client.ui.NameField;
import ru.realdocs.client.ui.Ui;
import ru.realdocs.client.ui.UiField;
import ru.realdocs.client.ui.UiScreen;

/**
 * Self-Service Postal Parcel Locker (Postamat) UI:
 * - Tab 0 (Pickup): 12 numbered steel cells + Passport One-Click Unlock + interactive 3x4 PIN Keypad + COD payment!
 * - Tab 1 (Deposit): load Parcel/Envelope/Document/Newspaper with Recipient, PIN, and optional COD price!
 * - Tab 2 (Vault & Settings): collect COD earnings, rename locker code, configure access.
 */
public final class ParcelLockerScreen extends UiScreen {
   private CompoundTag data;
   private int tab = 0;
   private int selCell = -1;
   private String pinInput = "";

   // Deposit draft state
   private int selInvSlot = -1;
   private String depTo = "";
   private String depPin = "";
   private String depCodItem = "minecraft:emerald";
   private int depCodCnt = 0;

   // Owner settings draft
   private String cfgCode = "POST-01";
   private String cfgMembers = "";
   private boolean cfgLocked = false;

   private int x0, y0, w0, h0;

   public ParcelLockerScreen(CompoundTag t) {
      super(Component.literal(L.t("Почтомат")));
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
      this.cfgCode = t.getString("Code");
      this.cfgMembers = t.getString("Members");
      this.cfgLocked = t.getBoolean("Locked");
   }

   private CompoundTag base() {
      CompoundTag t = new CompoundTag();
      t.putLong("Pos", this.data.getLong("Pos"));
      return t;
   }

   @Override
   protected void init() {
      this.w0 = Math.min(540, this.width - 16);
      this.h0 = Math.min(340, this.height - 14);
      this.x0 = (this.width - this.w0) / 2;
      this.y0 = (this.height - this.h0) / 2;

      int tx = this.x0 + 12;
      int ty = this.y0 + 28;
      int tw = (this.w0 - 32) / 3;
      this.button("📦 " + L.t("Получить"), tx, ty, tw, 20, () -> { this.tab = 0; this.rebuildWidgets(); }).selected(this.tab == 0);
      this.button("📥 " + L.t("Загрузить"), tx + tw + 4, ty, tw, 20, () -> { this.tab = 1; this.rebuildWidgets(); }).selected(this.tab == 1);
      int myPay = this.data.getInt("MyPayouts");
      String tab2Lbl = "💰 " + L.t("Касса / Настр.") + (myPay > 0 ? " (" + myPay + ")" : "");
      this.button(tab2Lbl, tx + (tw + 4) * 2, ty, tw, 20, () -> { this.tab = 2; this.rebuildWidgets(); }).selected(this.tab == 2);

      int cy = ty + 26;
      if (this.tab == 0) {
         this.initPickup(tx, cy);
      } else if (this.tab == 1) {
         this.initDeposit(tx, cy);
      } else {
         this.initSettings(tx, cy);
      }

      this.button(L.t("Закрыть"), this.x0 + this.w0 - 78, this.y0 + this.h0 - 26, 66, 18, this::onClose).ghost();
   }

   private void initPickup(int x, int y) {
      ListTag cells = this.data.getList("Cells", 10);
      int leftW = 310;
      int cellW = 98;
      int cellH = 44;

      // 3x4 grid of 12 numbered compartments
      for (int i = 0; i < Math.min(12, cells.size()); i++) {
         CompoundTag c = cells.getCompound(i);
         int col = i % 3;
         int row = i / 3;
         int cx = x + col * (cellW + 4);
         int cy = y + row * (cellH + 4);
         int idx = i;
         boolean occ = c.getBoolean("Occ");
         boolean mine = c.getBoolean("Mine");
         String num = String.format("#%02d", i + 1);
         String lbl = occ ? (num + (mine ? " ★" : " ●")) : (num + " " + L.t("своб."));
         this.button(lbl, cx, cy, cellW, 20, () -> {
            this.selCell = idx;
            this.rebuildWidgets();
         }).selected(this.selCell == idx);
      }

      // Right side: PIN Keypad + Unlock actions
      int rx = x + leftW + 8;
      int rw = this.x0 + this.w0 - 12 - rx;

      // 3x4 numeric keypad
      String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "OK"};
      int kw = (rw - 8) / 3;
      int ky0 = y + 36;
      for (int k = 0; k < 12; k++) {
         String key = keys[k];
         int kx = rx + (k % 3) * (kw + 4);
         int ky = ky0 + (k / 3) * 22;
         var b = this.button(key, kx, ky, kw, 19, () -> {
            if ("C".equals(key)) {
               this.pinInput = "";
               this.rebuildWidgets();
            } else if ("OK".equals(key)) {
               CompoundTag req = this.base();
               req.putInt("Cell", this.selCell);
               req.putString("Pin", this.pinInput);
               ClientOffice.req("locker_take_pin", req);
               this.pinInput = "";
            } else if (this.pinInput.length() < 4) {
               this.pinInput += key;
               this.rebuildWidgets();
            }
         });
         if ("OK".equals(key)) b.primary();
      }

      // Selected cell quick actions below keypad
      int ay = ky0 + 94;
      CompoundTag sel = (this.selCell >= 0 && this.selCell < cells.size()) ? cells.getCompound(this.selCell) : null;
      boolean hasOcc = sel != null && sel.getBoolean("Occ");
      boolean canPass = hasOcc && sel.getBoolean("CanPass");
      boolean isCod = hasOcc && sel.getInt("CodCnt") > 0;
      String passLbl = isCod
         ? L.t("Паспорт + оплатить ") + sel.getString("CodText")
         : L.t("Открыть по паспорту");
      this.button(passLbl, rx, ay, rw, 20, () -> {
         CompoundTag req = this.base();
         req.putInt("Cell", this.selCell);
         ClientOffice.req("locker_take_pass", req);
      }).primary().enabled(canPass);

      if (hasOcc && (sel.getBoolean("Sender") || this.data.getBoolean("IsOwner"))) {
         this.button(L.t("Забрать обратно"), rx, ay + 24, rw, 18, () -> {
            CompoundTag req = this.base();
            req.putInt("Cell", this.selCell);
            ClientOffice.req("locker_take_owner", req);
         }).ghost();
      }
   }

   private void initDeposit(int x, int y) {
      int half = (this.w0 - 36) / 2;
      ListTag inv = this.data.getList("Inv", 10);
      for (int i = 0; i < Math.min(8, inv.size()); i++) {
         CompoundTag it = inv.getCompound(i);
         int slot = it.getInt("Slot");
         String name = it.getString("Name");
         String autoTo = it.getString("To");
         String autoCodItem = it.getString("CodItem");
         int autoCodCnt = it.getInt("CodCnt");
         this.button(Ui.ellipsize(this.font, name, half - 10), x, y + 14 + i * 22, half, 19, () -> {
            this.selInvSlot = slot;
            if (!autoTo.isBlank()) this.depTo = autoTo;
            if (autoCodCnt > 0) {
               this.depCodItem = autoCodItem;
               this.depCodCnt = autoCodCnt;
            }
            this.rebuildWidgets();
         }).selected(this.selInvSlot == slot);
      }

      int rx = x + half + 12;
      this.nameField(rx, y + 14, half, L.t("Ник получателя (для паспорта)"), this.depTo, 32, v -> this.depTo = v, false, false);

      this.field(rx, y + 48, half, L.t("4 цифры (пусто = авто)"), this.depPin, 4, v -> this.depPin = v);

      this.field(rx, y + 84, half, "minecraft:emerald", this.depCodItem, 64, v -> this.depCodItem = v);

      this.button("−", rx, y + 110, 22, 18, () -> {
         this.depCodCnt = Math.max(0, this.depCodCnt - 1);
         this.rebuildWidgets();
      });
      this.button("+1", rx + 76, y + 110, 26, 18, () -> {
         this.depCodCnt = Math.min(256, this.depCodCnt + 1);
         this.rebuildWidgets();
      });
      this.button("+8", rx + 106, y + 110, 26, 18, () -> {
         this.depCodCnt = Math.min(256, this.depCodCnt + 8);
         this.rebuildWidgets();
      });
      this.button("0", rx + 136, y + 110, 22, 18, () -> {
         this.depCodCnt = 0;
         this.rebuildWidgets();
      }).ghost();

      this.button(L.t("Положить в ячейку"), rx, y + 144, half, 22, () -> {
         if (this.selInvSlot < 0) return;
         CompoundTag req = this.base();
         req.putInt("Slot", this.selInvSlot);
         req.putString("To", this.depTo);
         req.putString("Pin", this.depPin);
         req.putString("CodItem", this.depCodItem);
         req.putInt("CodCnt", this.depCodCnt);
         ClientOffice.req("locker_put", req);
         this.selInvSlot = -1;
         this.depPin = "";
      }).primary().enabled(this.selInvSlot >= 0);
   }

   private void initSettings(int x, int y) {
      int w = this.w0 - 24;
      int myPay = this.data.getInt("MyPayouts");
      this.button(L.t("Забрать выручку COD"), x, y + 26, 190, 22, () -> ClientOffice.req("locker_collect", this.base()))
         .primary().enabled(myPay > 0);

      if (this.data.getBoolean("IsOwner")) {
         int sy = y + 72;
         this.field(x, sy, 180, "POST-01", this.cfgCode, 20, v -> this.cfgCode = v);
         this.field(x, sy + 36, w, L.t("Доверенные игроки или @организации"), this.cfgMembers, 160, v -> this.cfgMembers = v);
         this.button(this.cfgLocked ? L.t("Загрузка: только доверенные") : L.t("Загрузка: все игроки"), x, sy + 64, 210, 20, () -> {
            this.cfgLocked = !this.cfgLocked;
            this.rebuildWidgets();
         });
         this.button(L.t("Сохранить настройки"), x, sy + 92, 180, 22, () -> {
            CompoundTag req = this.base();
            req.putString("Code", this.cfgCode);
            req.putString("Members", this.cfgMembers);
            req.putBoolean("Locked", this.cfgLocked);
            ClientOffice.req("locker_save", req);
         }).primary();
      }
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.renderBackground(g);
      String title = L.t("Почтомат") + " · #" + this.data.getString("Code");
      Ui.card(g, this.font, this.x0, this.y0, this.w0, this.h0, title);

      int x = this.x0 + 12;
      int cy = this.y0 + 54;
      if (this.tab == 0) {
         ListTag cells = this.data.getList("Cells", 10);
         int cellW = 98, cellH = 44;
         for (int i = 0; i < Math.min(12, cells.size()); i++) {
            CompoundTag c = cells.getCompound(i);
            int cx = x + (i % 3) * (cellW + 4);
            int rowY = cy + (i / 3) * (cellH + 4);
            if (c.getBoolean("Occ")) {
               String to = c.getString("To");
               String info = to.isEmpty() ? L.t("По ПИН-коду") : ("→ " + to);
               g.drawString(this.font, Ui.ellipsize(this.font, info, cellW - 4), cx + 2, rowY + 23, c.getBoolean("Mine") ? 0xFF68F088 : 0xFFE6C86E, false);
               if (c.getInt("CodCnt") > 0) {
                  g.drawString(this.font, Ui.ellipsize(this.font, "COD: " + c.getString("CodText"), cellW - 4), cx + 2, rowY + 33, 0xFFFFB040, false);
               } else if (!c.getString("Pin").isEmpty()) {
                  g.drawString(this.font, "PIN: " + c.getString("Pin"), cx + 2, rowY + 33, 0xFF88C8FF, false);
               }
            }
         }
         int rx = x + 318;
         int rw = this.x0 + this.w0 - 12 - rx;
         g.drawString(this.font, L.t("ПИН-код:"), rx, cy + 2, 0xFFB8C2D0, false);
         g.fill(rx, cy + 13, rx + rw, cy + 31, 0xFF0E1822);
         String pinView = this.pinInput.isEmpty() ? "____" : (this.pinInput + "_".repeat(4 - this.pinInput.length()));
         g.drawCenteredString(this.font, pinView, rx + rw / 2, cy + 18, 0xFF6CF4A4);
         String ph = this.data.getString("PassHolder");
         g.drawString(this.font, ph.isEmpty() ? L.t("Подсказка: возьмите паспорт в руку") : (L.t("Паспорт: ") + ph),
            x, this.y0 + this.h0 - 22, ph.isEmpty() ? 0xFF8892A2 : 0xFF68F088, false);
      } else if (this.tab == 1) {
         int half = (this.w0 - 36) / 2;
         int rx = x + half + 12;
         g.drawString(this.font, L.t("Выберите предмет из инвентаря:"), x, cy + 2, 0xFFD8DEE8, false);
         g.drawString(this.font, L.t("Получатель (необязательно):"), rx, cy + 2, 0xFFB8C2D0, false);
         g.drawString(this.font, L.t("ПИН-код (4 цифры):"), rx, cy + 36, 0xFFB8C2D0, false);
         g.drawString(this.font, L.t("Наложенный платёж (ID предмета):"), rx, cy + 72, 0xFFB8C2D0, false);
         g.drawString(this.font, String.valueOf(this.depCodCnt), rx + 46, cy + 115, 0xFFFFD666, false);
         g.drawString(this.font, L.t("Дрон может доставлять прямо сюда по адресу #") + this.data.getString("Code"),
            x, this.y0 + this.h0 - 22, 0xFF7CD4FF, false);
      } else {
         String payTxt = this.data.getString("PayoutText");
         g.drawString(this.font, L.t("Ожидает к выдаче (COD): ") + (payTxt.isEmpty() ? L.t("пусто") : payTxt),
            x, cy + 8, payTxt.isEmpty() ? 0xFF98A2B0 : 0xFF68F088, false);
         if (this.data.getBoolean("IsOwner")) {
            g.drawString(this.font, L.t("Код почтомата (для доставки дроном #КОД):"), x, cy + 60, 0xFFB8C2D0, false);
            g.drawString(this.font, L.t("Доверенные игроки / @организации:"), x, cy + 96, 0xFFB8C2D0, false);
         } else {
            g.drawString(this.font, L.t("Владелец почтомата: ") + this.data.getString("Owner"), x, cy + 64, 0xFF98A2B0, false);
         }
      }
      super.render(g, mx, my, pt);
   }
}
