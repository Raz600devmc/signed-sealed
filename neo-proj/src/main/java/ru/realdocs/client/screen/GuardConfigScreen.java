package ru.realdocs.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import ru.realdocs.L;
import ru.realdocs.blockentity.ReaderBE;
import ru.realdocs.client.ClientOffice;
import ru.realdocs.client.ui.NameField;
import ru.realdocs.client.ui.Ui;
import ru.realdocs.client.ui.UiField;
import ru.realdocs.client.ui.UiScreen;
import ru.realdocs.entity.BorderGuardEntity;

/**
 * Fully customizable 4-tab configuration GUI for the Border Guard NPC:
 *   Tab 0: Пост (name, uniform skin, stationary, invulnerable, access list, remove NPC)
 *   Tab 1: Правила (accepted kinds, filter, zone, required stamp/visa, auth/expiry/holder checks, mode)
 *   Tab 2: Реплики (fully editable greeting, approval, denial, and forgery phrases)
 *   Tab 3: Реакции и журнал (gate/door & alarm/shutter automation, duration, and live inspection log)
 */
public final class GuardConfigScreen extends UiScreen {
   private static final String[] TABS = new String[]{"Пост", "Правила", "Реплики", "Реакции и журнал"};
   private final CompoundTag data;
   private int tab;

   private String guardName;
   private int skin;
   private boolean stationary;
   private boolean invuln;
   private String members;

   private int kinds;
   private String filter;
   private String zone;
   private String reqStamp;
   private boolean checkAuth;
   private boolean checkExpiry;
   private boolean holder;
   private int mode;

   private String msgGreet;
   private String msgAllow;
   private String msgDeny;
   private String msgForge;

   private int allowAction;
   private int denyAction;
   private boolean alarmOnForge;
   private int pulse;
   private String feeItem;
   private int feeCnt;
   private int vault;
   private String vaultText;
   private boolean clearLog;

   private int x0;
   private int y0;
   private int w0;
   private int h0;

   public GuardConfigScreen(CompoundTag t) {
      super(Component.literal(L.t("Настройка пограничника")));
      this.data = t;
      this.guardName = L.t(BorderGuardEntity.localizeDefault(t.getString("GuardName")));
      this.skin = t.getInt("Skin");
      this.stationary = t.getBoolean("Stationary");
      this.invuln = t.getBoolean("Invuln");
      this.members = t.getString("Members");
      this.kinds = t.getInt("Kinds");
      this.filter = t.getString("Filter");
      this.zone = t.getString("Zone");
      this.reqStamp = t.getString("ReqStamp");
      this.checkAuth = t.getBoolean("CheckAuth");
      this.checkExpiry = t.getBoolean("CheckExpiry");
      this.holder = t.getBoolean("Holder");
      this.mode = t.getInt("Mode");
      this.msgGreet = L.t(BorderGuardEntity.localizeDefault(t.getString("MsgGreet")));
      this.msgAllow = L.t(BorderGuardEntity.localizeDefault(t.getString("MsgAllow")));
      this.msgDeny = L.t(BorderGuardEntity.localizeDefault(t.getString("MsgDeny")));
      this.msgForge = L.t(BorderGuardEntity.localizeDefault(t.getString("MsgForge")));
      this.allowAction = t.getInt("AllowAction");
      this.denyAction = t.getInt("DenyAction");
      this.alarmOnForge = t.getBoolean("AlarmOnForge");
      this.pulse = Math.max(1, t.getInt("Pulse"));
      this.feeItem = t.contains("FeeItem") ? t.getString("FeeItem") : "minecraft:emerald";
      this.feeCnt = t.getInt("FeeCnt");
      this.vault = t.getInt("Vault");
      this.vaultText = t.getString("VaultText");
   }

   @Override
   protected void init() {
      this.w0 = Math.min(540, this.width - 24);
      this.h0 = Math.min(340, this.height - 16);
      this.x0 = (this.width - this.w0) / 2;
      this.y0 = (this.height - this.h0) / 2;

      int x = this.x0 + 14;
      int w = this.w0 - 28;
      int half = (w - 8) / 2;

      // Top 4 tab buttons
      int tw = (w - 12) / 4;
      for (int i = 0; i < TABS.length; i++) {
         int idx = i;
         this.button(L.t(TABS[i]), x + i * (tw + 4), this.y0 + 26, tw, 18, () -> {
            this.tab = idx;
            this.rebuildWidgets();
         }).selected(this.tab == i);
      }

      int y = this.y0 + 62;

      if (this.tab == 0) {
         // --- TAB 0: POST & APPEARANCE ---
         UiField nf = this.field(x, y, half, L.t("например, Инспектор КПП №1"), this.guardName, 36, s -> this.guardName = s);
         nf.label(L.t("Имя / должность НПС"));
         this.button(L.t("Форма: ") + L.t(BorderGuardEntity.SKIN_NAMES[Math.floorMod(this.skin, BorderGuardEntity.SKIN_COUNT)]), x + half + 8, y, w - half - 8, 18, () -> {
            this.skin = (this.skin + 1) % BorderGuardEntity.SKIN_COUNT;
            this.rebuildWidgets();
         });
         y += 38;

         this.button(this.stationary ? L.t("Стоит на посту: Да") : L.t("Стоит на посту: Нет"), x, y, half, 18, () -> {
            this.stationary = !this.stationary;
            this.rebuildWidgets();
         }).selected(this.stationary);

         this.button(this.invuln ? L.t("Неуязвимый: Да") : L.t("Неуязвимый: Нет"), x + half + 8, y, w - half - 8, 18, () -> {
            this.invuln = !this.invuln;
            this.rebuildWidgets();
         }).selected(this.invuln);
         y += 38;

         NameField mf = this.nameField(x, y, w, L.t("ники или @организация через запятую"), this.members, 600, s -> this.members = s, true, false);
         mf.label(L.t("Кто ещё может настраивать пограничника"));
         y += 38;

         UiField ff = this.field(x, y, half - 76, "minecraft:emerald", this.feeItem, 64, s -> this.feeItem = s);
         ff.label(L.t("Визовый сбор / пошлина (0 = бесплатно)"));
         this.button("−", x + half - 72, y, 20, 18, () -> {
            this.feeCnt = Math.max(0, this.feeCnt - 1);
            this.rebuildWidgets();
         });
         this.button("+", x + half - 20, y, 20, 18, () -> {
            this.feeCnt = Math.min(64, this.feeCnt + 1);
            this.rebuildWidgets();
         });
         this.button(L.t("Забрать кассу: ") + (this.vault > 0 ? this.vaultText : "0"), x + half + 8, y, w - half - 8, 18, () -> {
            CompoundTag t = new CompoundTag();
            t.putInt("EntityId", this.data.getInt("EntityId"));
            ClientOffice.req("guard_collect", t);
         }).enabled(this.vault > 0);
         y += 30;

         this.button(L.t("Снять пограничника с поста (вернуть предмет)"), x, y, w, 20, () -> {
            CompoundTag t = new CompoundTag();
            t.putInt("EntityId", this.data.getInt("EntityId"));
            ClientOffice.req("guard_remove", t);
            this.onClose();
         }).ghost();

      } else if (this.tab == 1) {
         // --- TAB 1: INSPECTION RULES ---
         for (int i = 0; i < 4; i++) {
            int bit = 1 << i;
            this.button(L.t(ReaderBE.KIND_NAMES[i]), x + (i % 2) * (half + 8), y + (i / 2) * 22, i % 2 == 0 ? half : w - half - 8, 18, () -> {
               this.kinds ^= bit;
               this.rebuildWidgets();
            }).selected((this.kinds & bit) != 0);
         }
         y += 58;

         UiField ff = this.field(x, y, half, L.t("организация, страна, тип…"), this.filter, 120, s -> this.filter = s);
         ff.label(L.t("Фильтр (пусто — любые)"));

         UiField zf = this.field(x + half + 8, y, w - half - 8, L.t("например, КПП-1"), this.zone, 32, s -> this.zone = s);
         zf.label(L.t("Зона пропусков"));
         y += 38;

         UiField sf = this.field(x, y, w, L.t("ID или организация печати/визы (пусто — не требуется)"), this.reqStamp, 64, s -> this.reqStamp = s);
         sf.label(L.t("Обязательная печать / виза"));
         y += 34;

         int third = (w - 8) / 3;
         this.button(this.checkAuth ? L.t("Проверка подлинности: Да") : L.t("Проверка подлинности: Нет"), x, y, third, 18, () -> {
            this.checkAuth = !this.checkAuth;
            this.rebuildWidgets();
         }).selected(this.checkAuth);

         this.button(this.checkExpiry ? L.t("Срок действия: Да") : L.t("Срок действия: Нет"), x + third + 4, y, third, 18, () -> {
            this.checkExpiry = !this.checkExpiry;
            this.rebuildWidgets();
         }).selected(this.checkExpiry);

         this.button(this.holder ? L.t("Только владелец") : L.t("Любой предъявитель"), x + (third + 4) * 2, y, w - (third + 4) * 2, 18, () -> {
            this.holder = !this.holder;
            this.rebuildWidgets();
         }).selected(this.holder);
         y += 26;

         this.button(L.t("Режим: ") + L.t(ReaderBE.MODES[this.mode]), x, y, w, 18, () -> {
            this.mode = (this.mode + 1) % ReaderBE.MODES.length;
            this.rebuildWidgets();
         });

      } else if (this.tab == 2) {
         // --- TAB 2: CUSTOM DIALOGUE ---
         UiField f1 = this.field(x, y, w, L.t("Документы, пожалуйста."), this.msgGreet, 100, s -> this.msgGreet = s);
         f1.label(L.t("Приветствие (при обращении без документа)"));
         y += 40;

         UiField f2 = this.field(x, y, w, L.t("Всё в порядке. Проходите."), this.msgAllow, 100, s -> this.msgAllow = s);
         f2.label(L.t("Фраза при одобрении"));
         y += 40;

         UiField f3 = this.field(x, y, w, L.t("Отказано во въезде!"), this.msgDeny, 100, s -> this.msgDeny = s);
         f3.label(L.t("Фраза при отказе"));
         y += 40;

         UiField f4 = this.field(x, y, w, L.t("Подделка! Охрана, тревога!"), this.msgForge, 100, s -> this.msgForge = s);
         f4.label(L.t("Фраза при обнаружении подделки"));
         y += 32;

         this.button(L.t("Сбросить реплики по умолчанию"), x, y, 220, 18, () -> {
            this.msgGreet = L.t("Документы, пожалуйста.");
            this.msgAllow = L.t("Всё в порядке. Проходите.");
            this.msgDeny = L.t("Отказано во въезде!");
            this.msgForge = L.t("Подделка! Охрана, тревога!");
            this.rebuildWidgets();
         }).ghost();

      } else {
         // --- TAB 3: AUTOMATION REACTIONS & LOG ---
         int leftW = Math.min(240, w * 48 / 100);
         int rx = x + leftW + 12;
         int rw = w - leftW - 12;

         this.button(L.t(BorderGuardEntity.ALLOW_ACTIONS[this.allowAction]), x, y + 6, leftW, 18, () -> {
            this.allowAction = (this.allowAction + 1) % BorderGuardEntity.ALLOW_ACTIONS.length;
            this.rebuildWidgets();
         });
         y += 42;

         this.button(L.t(BorderGuardEntity.DENY_ACTIONS[this.denyAction]), x, y + 6, leftW, 18, () -> {
            this.denyAction = (this.denyAction + 1) % BorderGuardEntity.DENY_ACTIONS.length;
            this.rebuildWidgets();
         });
         y += 36;

         this.button(this.alarmOnForge ? L.t("Тревога при подделке: Да") : L.t("Тревога при подделке: Нет"), x, y, leftW, 18, () -> {
            this.alarmOnForge = !this.alarmOnForge;
            this.rebuildWidgets();
         }).selected(this.alarmOnForge);
         y += 38;

         this.button("−", x, y, 22, 18, () -> {
            this.pulse = Math.max(1, this.pulse - 1);
            this.rebuildWidgets();
         });
         this.button("+", x + leftW - 22, y, 22, 18, () -> {
            this.pulse = Math.min(30, this.pulse + 1);
            this.rebuildWidgets();
         });

         this.button(L.t("Очистить журнал"), rx, this.y0 + this.h0 - 58, Math.min(130, rw), 18, () -> {
            this.clearLog = true;
            this.save();
         }).ghost();
      }

      // Bottom Save & Close bar
      int by = this.y0 + this.h0 - 28;
      this.button(L.t("Сохранить"), x, by, 120, 20, this::save).primary();
      this.button(L.t("Закрыть"), this.x0 + this.w0 - 80, by, 66, 20, this::onClose).ghost();
   }

   private static String unlocalizeDefault(String value, String defKey) {
      return value != null && value.equals(L.t(defKey)) ? defKey : value;
   }

   private void save() {
      CompoundTag t = new CompoundTag();
      t.putInt("EntityId", this.data.getInt("EntityId"));
      t.putString("GuardName", unlocalizeDefault(this.guardName, BorderGuardEntity.DEFAULT_NAME));
      t.putInt("Skin", this.skin);
      t.putBoolean("Stationary", this.stationary);
      t.putBoolean("Invuln", this.invuln);
      t.putString("Members", this.members);
      t.putInt("Kinds", this.kinds);
      t.putString("Filter", this.filter);
      t.putString("Zone", this.zone);
      t.putString("ReqStamp", this.reqStamp);
      t.putBoolean("CheckAuth", this.checkAuth);
      t.putBoolean("CheckExpiry", this.checkExpiry);
      t.putBoolean("Holder", this.holder);
      t.putInt("Mode", this.mode);
      t.putString("MsgGreet", unlocalizeDefault(this.msgGreet, BorderGuardEntity.DEFAULT_GREET));
      t.putString("MsgAllow", unlocalizeDefault(this.msgAllow, BorderGuardEntity.DEFAULT_ALLOW));
      t.putString("MsgDeny", unlocalizeDefault(this.msgDeny, BorderGuardEntity.DEFAULT_DENY));
      t.putString("MsgForge", unlocalizeDefault(this.msgForge, BorderGuardEntity.DEFAULT_FORGE));
      t.putInt("AllowAction", this.allowAction);
      t.putInt("DenyAction", this.denyAction);
      t.putBoolean("AlarmOnForge", this.alarmOnForge);
      t.putInt("Pulse", this.pulse);
      t.putString("FeeItem", this.feeItem);
      t.putInt("FeeCnt", this.feeCnt);
      t.putBoolean("ClearLog", this.clearLog);
      ClientOffice.req("guard_save", t);
      this.onClose();
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.renderBackground(g);
      Ui.card(g, this.font, this.x0, this.y0, this.w0, this.h0, L.t("Настройка пограничника") + " · " + this.guardName);

      int x = this.x0 + 14;
      int w = this.w0 - 28;

      if (this.tab == 0) {
         int half = (w - 8) / 2;
         g.drawCenteredString(this.font, String.valueOf(this.feeCnt), x + half - 36, this.y0 + 181, 0xFFFFD666);
         g.drawString(this.font, L.t("Владелец: ") + this.data.getString("Owner") + " · " + L.t("Проходов: ") + this.data.getInt("Passes"), x, this.y0 + this.h0 - 50, -9543342, false);
      } else if (this.tab == 1) {
         Ui.label(g, this.font, L.t("Какие документы проверять"), x + 1, this.y0 + 52);
      } else if (this.tab == 3) {
         int leftW = Math.min(240, w * 48 / 100);
         int rx = x + leftW + 12;
         int rw = w - leftW - 12;
         int y = this.y0 + 62;
         Ui.label(g, this.font, L.t("При одобрении"), x + 1, y - 4);
         Ui.label(g, this.font, L.t("При отказе"), x + 1, y + 38);
         Ui.label(g, this.font, L.t("Длительность сигнала / тревоги"), x + 1, y + 106);
         g.drawCenteredString(this.font, this.pulse + L.t(" с"), x + leftW / 2, y + 121, -1183755);

         Ui.section(g, this.font, L.t("Журнал проверок"), rx, this.y0 + 54, rw);
         g.drawString(this.font, L.t("Проходов: ") + this.data.getInt("Passes"), rx, this.y0 + 68, -9543342, false);
         ListTag log = this.data.getList("Log", 8);
         int ly = this.y0 + 82;
         int maxY = this.y0 + this.h0 - 66;
         if (log.isEmpty() || this.clearLog) {
            g.drawString(this.font, L.t("Пока пусто."), rx, ly, -6253953, false);
         } else {
            for (int i = 0; i < log.size() && ly + 10 <= maxY; i++) {
               String s = log.getString(i);
               int col = s.contains("✔") ? -10628481 : -1088669;
               g.drawString(this.font, Ui.ellipsize(this.font, L.t(s), rw), rx, ly, col, false);
               ly += 11;
            }
         }
      }

      super.render(g, mx, my, pt);
   }
}
