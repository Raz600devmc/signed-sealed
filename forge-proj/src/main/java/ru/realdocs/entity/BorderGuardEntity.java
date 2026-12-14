package ru.realdocs.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import ru.realdocs.L;
import ru.realdocs.Perms;
import ru.realdocs.blockentity.ReaderBE;
import ru.realdocs.server.GuardService;
import ru.realdocs.server.OrgService;

/**
 * Customizable Border Guard NPC for checkpoints and roleplay servers.
 * Inspects passports, ID cards, tickets, documents and passes according to owner-configured rules,
 * speaks custom phrases, and can open nearby gates/doors or trigger alarms and close shutters.
 */
public class BorderGuardEntity extends Mob {
   public static final int SKIN_COUNT = 4;
   public static final String[] SKIN_NAMES = new String[]{"Пограничник (олива)", "Таможня (синий)", "Охрана (тёмный)", "Пустынный (хаки)"};
   public static final String[] ALLOW_ACTIONS = new String[]{"Только реплика", "Открыть турникет / дверь рядом", "Открыть турникет и окно КПП"};
   public static final String[] DENY_ACTIONS = new String[]{"Только реплика", "Включить сигнализацию рядом", "Тревога и закрыть окно КПП"};

   private static final EntityDataAccessor<Integer> DATA_SKIN = SynchedEntityData.defineId(BorderGuardEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> DATA_STATIONARY = SynchedEntityData.defineId(BorderGuardEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> DATA_INVULN = SynchedEntityData.defineId(BorderGuardEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Float> DATA_HOME_YAW = SynchedEntityData.defineId(BorderGuardEntity.class, EntityDataSerializers.FLOAT);

   public String ownerUuid = "";
   public String ownerName = "";
   public final List<String> members = new ArrayList<>();
   public boolean locked;

   public String guardName = "Пограничник";
   public int kinds = ReaderBE.K_PASSPORT | ReaderBE.K_CARD | ReaderBE.K_TICKET | ReaderBE.K_DOCUMENT;
   public String filter = "";
   public String zone = "";
   public String reqStamp = "";
   public boolean checkAuth = true;
   public boolean checkExpiry = true;
   public boolean holderOnly = true;
   public int mode = ReaderBE.MODE_CHECK;

   public String msgGreet = "Документы, пожалуйста.";
   public String msgAllow = "Всё в порядке. Проходите.";
   public String msgDeny = "Отказано во въезде!";
   public String msgForge = "Подделка! Охрана, тревога!";

   public int allowAction = 1;
   public int denyAction = 1;
   public boolean alarmOnForge = true;
   public int pulse = 5;
   public String feeItem = "minecraft:emerald";
   public int feeCount = 0;
   public int vaultCount = 0;

   public int passes;
   public final List<String> log = new ArrayList<>();

   public BorderGuardEntity(EntityType<? extends BorderGuardEntity> type, Level level) {
      super(type, level);
      this.setPersistenceRequired();
      this.setCustomNameVisible(true);
      this.setCustomName(L.c(L.k(this.guardName)));
   }

   public static AttributeSupplier.Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MAX_HEALTH, 40.0)
         .add(Attributes.MOVEMENT_SPEED, 0.25)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   @Override
   protected void registerGoals() {
      this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 7.0F));
   }

   @Override
   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(DATA_SKIN, 0);
      this.entityData.define(DATA_STATIONARY, true);
      this.entityData.define(DATA_INVULN, true);
      this.entityData.define(DATA_HOME_YAW, 0.0F);
   }

   public int getSkin() {
      return Math.floorMod(this.entityData.get(DATA_SKIN), SKIN_COUNT);
   }

   public void setSkin(int skin) {
      this.entityData.set(DATA_SKIN, Math.floorMod(skin, SKIN_COUNT));
   }

   public boolean isStationary() {
      return this.entityData.get(DATA_STATIONARY);
   }

   public void setStationary(boolean v) {
      this.entityData.set(DATA_STATIONARY, v);
   }

   public boolean isGuardInvulnerable() {
      return this.entityData.get(DATA_INVULN);
   }

   public void setGuardInvulnerable(boolean v) {
      this.entityData.set(DATA_INVULN, v);
   }

   public float getHomeYaw() {
      return this.entityData.get(DATA_HOME_YAW);
   }

   public void setHomeYaw(float yaw) {
      this.entityData.set(DATA_HOME_YAW, yaw);
      this.setYRot(yaw);
      this.yBodyRot = yaw;
      this.yHeadRot = yaw;
   }

   public static final String DEFAULT_NAME = "Пограничник";
   public static final String DEFAULT_GREET = "Документы, пожалуйста.";
   public static final String DEFAULT_ALLOW = "Всё в порядке. Проходите.";
   public static final String DEFAULT_DENY = "Отказано во въезде!";
   public static final String DEFAULT_FORGE = "Подделка! Охрана, тревога!";

   public static String localizeDefault(String s) {
      if (s == null || s.isEmpty()) {
         return "";
      }
      if (DEFAULT_NAME.equals(s) || DEFAULT_GREET.equals(s) || DEFAULT_ALLOW.equals(s)
         || DEFAULT_DENY.equals(s) || DEFAULT_FORGE.equals(s)) {
         return L.k(s);
      }
      return s;
   }

   public void applyGuardName(String name) {
      this.guardName = name == null || name.isBlank() ? DEFAULT_NAME : name;
      this.setCustomName(L.c(localizeDefault(this.guardName)));
      this.setCustomNameVisible(true);
   }

   @Override
   public void aiStep() {
      super.aiStep();
      if (this.isStationary()) {
         this.setDeltaMovement(0.0, this.getDeltaMovement().y < 0.0 ? this.getDeltaMovement().y : 0.0, 0.0);
         this.yBodyRot = this.getHomeYaw();
         this.setYRot(this.getHomeYaw());
      }
   }

   @Override
   public boolean isPushable() {
      return !this.isStationary();
   }

   @Override
   public boolean hurt(DamageSource source, float amount) {
      if (this.isGuardInvulnerable() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         return false;
      }
      return super.hurt(source, amount);
   }

   @Override
   public boolean removeWhenFarAway(double dist) {
      return false;
   }

   @Override
   protected InteractionResult mobInteract(Player player, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      }
      if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
         GuardService.interact(sp, this);
      }
      return InteractionResult.sidedSuccess(this.level().isClientSide);
   }

   public boolean canConfigure(ServerPlayer sp) {
      if (this.ownerUuid.isEmpty() || this.ownerUuid.equals(sp.getUUID().toString()) || Perms.has(sp, Perms.ADMIN)) {
         return true;
      }
      String me = sp.getGameProfile().getName().toLowerCase(Locale.ROOT);
      String meUuid = sp.getUUID().toString();
      for (String m : this.members) {
         if (m.startsWith("@") ? OrgService.member(sp.server, m.substring(1), meUuid) : m.toLowerCase(Locale.ROOT).equals(me)) {
            return true;
         }
      }
      return false;
   }

   public String membersText() {
      return String.join(", ", this.members);
   }

   public void setMembers(String text) {
      this.members.clear();
      if (text == null) {
         return;
      }
      for (String s : text.split("[,;]+")) {
         String n = s.strip();
         if (n.startsWith("@")) {
            if (n.length() > 1 && n.length() <= 41 && this.members.size() < 32 && !this.members.contains(n)) {
               this.members.add(n);
            }
         } else {
            for (String w : n.split("\\s+")) {
               if (!w.isEmpty() && w.length() <= 16 && this.members.size() < 32 && !this.members.contains(w)) {
                  this.members.add(w);
               }
            }
         }
      }
   }

   public void addLog(String line) {
      this.log.add(line);
      while (this.log.size() > 14) {
         this.log.remove(0);
      }
   }

   @Override
   public void addAdditionalSaveData(CompoundTag t) {
      super.addAdditionalSaveData(t);
      t.putString("Owner", this.ownerUuid);
      t.putString("OwnerName", this.ownerName);
      t.putString("Members", String.join(",", this.members));
      t.putBoolean("Locked", this.locked);
      t.putString("GuardName", this.guardName);
      t.putInt("Skin", this.getSkin());
      t.putBoolean("Stationary", this.isStationary());
      t.putBoolean("GuardInvuln", this.isGuardInvulnerable());
      t.putFloat("HomeYaw", this.getHomeYaw());
      t.putInt("Kinds", this.kinds);
      t.putString("Filter", this.filter);
      t.putString("Zone", this.zone);
      t.putString("ReqStamp", this.reqStamp);
      t.putBoolean("CheckAuth", this.checkAuth);
      t.putBoolean("CheckExpiry", this.checkExpiry);
      t.putBoolean("HolderOnly", this.holderOnly);
      t.putInt("Mode", this.mode);
      t.putString("MsgGreet", this.msgGreet);
      t.putString("MsgAllow", this.msgAllow);
      t.putString("MsgDeny", this.msgDeny);
      t.putString("MsgForge", this.msgForge);
      t.putInt("AllowAction", this.allowAction);
      t.putInt("DenyAction", this.denyAction);
      t.putBoolean("AlarmOnForge", this.alarmOnForge);
      t.putInt("Pulse", this.pulse);
      t.putString("FeeItem", this.feeItem);
      t.putInt("FeeCnt", this.feeCount);
      t.putInt("Vault", this.vaultCount);
      t.putInt("Passes", this.passes);
      ListTag l = new ListTag();
      for (String s : this.log) {
         l.add(StringTag.valueOf(s));
      }
      t.put("Log", l);
   }

   @Override
   public void readAdditionalSaveData(CompoundTag t) {
      super.readAdditionalSaveData(t);
      this.ownerUuid = t.getString("Owner");
      this.ownerName = t.getString("OwnerName");
      this.setMembers(t.getString("Members"));
      this.locked = t.getBoolean("Locked");
      if (t.contains("GuardName")) {
         this.applyGuardName(t.getString("GuardName"));
      }
      this.setSkin(t.getInt("Skin"));
      this.setStationary(!t.contains("Stationary") || t.getBoolean("Stationary"));
      this.setGuardInvulnerable(!t.contains("GuardInvuln") || t.getBoolean("GuardInvuln"));
      if (t.contains("HomeYaw")) {
         this.setHomeYaw(t.getFloat("HomeYaw"));
      }
      this.kinds = t.contains("Kinds") ? t.getInt("Kinds") & 15 : 15;
      this.filter = t.getString("Filter");
      this.zone = t.getString("Zone");
      this.reqStamp = t.getString("ReqStamp");
      this.checkAuth = !t.contains("CheckAuth") || t.getBoolean("CheckAuth");
      this.checkExpiry = !t.contains("CheckExpiry") || t.getBoolean("CheckExpiry");
      this.holderOnly = !t.contains("HolderOnly") || t.getBoolean("HolderOnly");
      this.mode = Math.max(0, Math.min(2, t.getInt("Mode")));
      if (t.contains("MsgGreet")) this.msgGreet = t.getString("MsgGreet");
      if (t.contains("MsgAllow")) this.msgAllow = t.getString("MsgAllow");
      if (t.contains("MsgDeny")) this.msgDeny = t.getString("MsgDeny");
      if (t.contains("MsgForge")) this.msgForge = t.getString("MsgForge");
      this.allowAction = t.contains("AllowAction") ? Math.max(0, Math.min(2, t.getInt("AllowAction"))) : 1;
      this.denyAction = t.contains("DenyAction") ? Math.max(0, Math.min(2, t.getInt("DenyAction"))) : 1;
      this.alarmOnForge = !t.contains("AlarmOnForge") || t.getBoolean("AlarmOnForge");
      this.pulse = t.contains("Pulse") ? Math.max(1, Math.min(30, t.getInt("Pulse"))) : 5;
      this.feeItem = t.contains("FeeItem") ? t.getString("FeeItem") : "minecraft:emerald";
      this.feeCount = Math.max(0, t.getInt("FeeCnt"));
      this.vaultCount = Math.max(0, t.getInt("Vault"));
      this.passes = t.getInt("Passes");
      this.log.clear();
      ListTag l = t.getList("Log", 8);
      for (int i = 0; i < l.size(); i++) {
         this.log.add(l.getString(i));
      }
   }
}
