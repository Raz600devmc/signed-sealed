package ru.realdocs.blockentity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.ModEntities;

/**
 * State and configuration for a motorized Barrier Gate with vehicle/mount & contraband inspection.
 */
public class BarrierGateBE extends OfficeBE {
   public static final String DEFAULT_CONTRABAND = "tnt,gunpowder,crossbow,bow,sword,trident,splash_potion,lingering_potion,flint_and_steel,fire_charge";
   public static final int MAX_LOG = 14;

   /** Boom arm length in blocks (2..5). */
   public int armLength = 3;
   /** Seconds the barrier stays open after approval (2..30). */
   public int openTime = 6;
   /** Bitmask of accepted document kinds (ReaderBE.K_*). */
   public int kinds = ReaderBE.K_PASSPORT | ReaderBE.K_CARD | ReaderBE.K_TICKET | ReaderBE.K_DOCUMENT;
   /** Optional org / issuer / zone keyword filter. */
   public String filter = "";
   /** Only the document's named holder may pass. */
   public boolean holderOnly = true;
   /** Automatically check approaching players on mounts/vehicles. */
   public boolean autoScan = true;
   /** Require being mounted on a vehicle/horse/boat/minecart to pass. */
   public boolean vehiclesOnly = false;
   /** Inspect rider + vehicle trunk/saddlebags for contraband items. */
   public boolean checkContraband = true;
   /** Comma-separated item ID/name substrings treated as contraband. */
   public String contraband = DEFAULT_CONTRABAND;
   /** Trigger nearby Alarm Beacons when forgery or contraband is detected. */
   public boolean alarmOnDeny = true;
   /** Optional custom checkpoint lane label. */
   public String label = "";
   /** Optional toll fee item ID and count (0 = free). */
   public String feeItem = "minecraft:emerald";
   public int feeCount = 0;
   public int vaultCount = 0;

   public int passes;
   public final List<String> log = new ArrayList<>();

   // Runtime state (not saved)
   public long openUntil;
   public long signalUntil;
   public boolean redstonePowered;
   public int scanCooldown;
   public long lastDenyTick;

   // Client-side smooth boom animation (0 = closed/horizontal, 1 = open/vertical)
   public float anim = 0.0F;
   public float prevAnim = 0.0F;

   public BarrierGateBE(BlockPos pos, BlockState state) {
      super(ModEntities.BARRIER_GATE.get(), pos, state);
   }

   @Override
   public net.minecraft.world.phys.AABB getRenderBoundingBox() {
      // Expand render frustum box to cover the full 2..5 block boom arm both horizontally and raised vertically!
      return new net.minecraft.world.phys.AABB(this.worldPosition).inflate(6.5);
   }

   public void addLog(String line) {
      this.log.add(line);
      while (this.log.size() > MAX_LOG) {
         this.log.remove(0);
      }
      this.setChanged();
   }

   @Override
   protected void writeClient(CompoundTag t) {
      t.putInt("ArmLen", this.armLength);
   }

   @Override
   protected void readClient(CompoundTag t) {
      this.armLength = t.contains("ArmLen") ? Math.max(2, Math.min(5, t.getInt("ArmLen"))) : 3;
   }

   @Override
   protected void writeData(CompoundTag t) {
      t.putInt("ArmLen", this.armLength);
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
   protected void readData(CompoundTag t) {
      this.armLength = t.contains("ArmLen") ? Math.max(2, Math.min(5, t.getInt("ArmLen"))) : 3;
      this.openTime = t.contains("OpenTime") ? Math.max(2, Math.min(30, t.getInt("OpenTime"))) : 6;
      this.kinds = t.contains("Kinds") ? (t.getInt("Kinds") & 15) : 15;
      this.filter = t.getString("Filter");
      this.holderOnly = !t.contains("HolderOnly") || t.getBoolean("HolderOnly");
      this.autoScan = !t.contains("AutoScan") || t.getBoolean("AutoScan");
      this.vehiclesOnly = t.getBoolean("VehiclesOnly");
      this.checkContraband = !t.contains("CheckContraband") || t.getBoolean("CheckContraband");
      this.contraband = t.contains("Contraband") ? t.getString("Contraband") : DEFAULT_CONTRABAND;
      this.alarmOnDeny = !t.contains("AlarmOnDeny") || t.getBoolean("AlarmOnDeny");
      this.label = t.getString("Label");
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
