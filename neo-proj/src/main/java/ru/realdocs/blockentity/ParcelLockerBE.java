package ru.realdocs.blockentity;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.ModEntities;

/**
 * Self-service Parcel Locker (Postamat): 12 steel compartments with Recipient / 4-digit PIN / Passport unlock,
 * Cash on Delivery (COD) payment collection, and Courier Drone direct drop-off!
 */
public class ParcelLockerBE extends OfficeBE {
   public static final int CELL_COUNT = 12;
   private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED = new ConcurrentHashMap<>();

   public String code = "POST-01";
   public final Cell[] cells = new Cell[CELL_COUNT];
   /** Accumulated COD earnings waiting to be collected by sender UUID (or "owner"): key -> "itemId|count". */
   public final Map<String, CodPayout> payouts = new LinkedHashMap<>();

   public ParcelLockerBE(BlockPos pos, BlockState state) {
      super(ModEntities.PARCEL_LOCKER.get(), pos, state);
      for (int i = 0; i < CELL_COUNT; i++) {
         this.cells[i] = new Cell();
      }
   }

   public static Set<BlockPos> loadedIn(ResourceKey<Level> dim) {
      return LOADED.get(dim);
   }

   @Override
   public void setLevel(Level level) {
      super.setLevel(level);
      if (level != null && !level.isClientSide) {
         LOADED.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(this.worldPosition.immutable());
         this.registerInWorld();
      }
   }

   @Override
   public void sync() {
      super.sync();
      this.registerInWorld();
   }

   public int countFreeCells() {
      int n = 0;
      for (int i = 0; i < CELL_COUNT; i++) {
         if (this.cells[i].item.isEmpty()) n++;
      }
      return n;
   }

   public void registerInWorld() {
      if (this.level instanceof net.minecraft.server.level.ServerLevel sl) {
         ru.realdocs.data.OfficeData.get(sl.getServer()).putLocker(
            sl.dimension().location().toString(), this.worldPosition.asLong(), this.code, this.ownerName, this.countFreeCells()
         );
      }
   }

   @Override
   public void setRemoved() {
      if (this.level != null && !this.level.isClientSide) {
         Set<BlockPos> s = LOADED.get(this.level.dimension());
         if (s != null) s.remove(this.worldPosition);
      }
      super.setRemoved();
   }

   @Override
   public void onChunkUnloaded() {
      if (this.level != null && !this.level.isClientSide) {
         Set<BlockPos> s = LOADED.get(this.level.dimension());
         if (s != null) s.remove(this.worldPosition);
      }
      super.onChunkUnloaded();
   }

   public int findFreeCell() {
      for (int i = 0; i < CELL_COUNT; i++) {
         if (this.cells[i].item.isEmpty()) return i;
      }
      return -1;
   }

   public void addPayout(String key, String itemId, int count) {
      if (key == null || key.isEmpty() || count <= 0) return;
      CodPayout p = this.payouts.get(key);
      if (p != null && p.itemId.equals(itemId)) {
         p.count += count;
      } else {
         String k2 = p == null ? key : key + "#" + this.payouts.size();
         this.payouts.put(k2, new CodPayout(itemId, count));
      }
      this.setChanged();
   }

   @Override
   protected void writeData(CompoundTag t, HolderLookup.Provider reg) {
      t.putString("Code", this.code);
      ListTag cl = new ListTag();
      for (int i = 0; i < CELL_COUNT; i++) {
         cl.add(this.cells[i].write(reg));
      }
      t.put("Cells", cl);
      ListTag pl = new ListTag();
      for (Map.Entry<String, CodPayout> e : this.payouts.entrySet()) {
         CompoundTag c = new CompoundTag();
         c.putString("K", e.getKey());
         c.putString("Item", e.getValue().itemId);
         c.putInt("Cnt", e.getValue().count);
         pl.add(c);
      }
      t.put("Payouts", pl);
   }

   @Override
   protected void readData(CompoundTag t, HolderLookup.Provider reg) {
      this.code = t.contains("Code") && !t.getString("Code").isBlank() ? t.getString("Code") : "POST-01";
      ListTag cl = t.getList("Cells", 10);
      for (int i = 0; i < CELL_COUNT; i++) {
         this.cells[i] = i < cl.size() ? Cell.read(cl.getCompound(i), reg) : new Cell();
      }
      this.payouts.clear();
      ListTag pl = t.getList("Payouts", 10);
      for (int i = 0; i < pl.size(); i++) {
         CompoundTag c = pl.getCompound(i);
         if (c.getInt("Cnt") > 0) {
            this.payouts.put(c.getString("K"), new CodPayout(c.getString("Item"), c.getInt("Cnt")));
         }
      }
      this.registerInWorld();
   }

   public static final class Cell {
      public ItemStack item = ItemStack.EMPTY;
      public String recipient = "";
      public String senderUuid = "";
      public String senderName = "";
      public String pin = "";
      public String codItem = "";
      public int codCount;
      public long time;

      public void clear() {
         this.item = ItemStack.EMPTY;
         this.recipient = "";
         this.senderUuid = "";
         this.senderName = "";
         this.pin = "";
         this.codItem = "";
         this.codCount = 0;
         this.time = 0L;
      }

      CompoundTag write(HolderLookup.Provider reg) {
         CompoundTag t = new CompoundTag();
         if (!this.item.isEmpty()) {
            t.put("Item", this.item.saveOptional(reg));
            t.putString("To", this.recipient);
            t.putString("FromU", this.senderUuid);
            t.putString("FromN", this.senderName);
            t.putString("Pin", this.pin);
            t.putString("CodItem", this.codItem);
            t.putInt("CodCnt", this.codCount);
            t.putLong("Time", this.time);
         }
         return t;
      }

      static Cell read(CompoundTag t, HolderLookup.Provider reg) {
         Cell c = new Cell();
         if (t.contains("Item", 10)) {
            c.item = ItemStack.parseOptional(reg, t.getCompound("Item"));
            c.recipient = t.getString("To");
            c.senderUuid = t.getString("FromU");
            c.senderName = t.getString("FromN");
            c.pin = t.getString("Pin");
            c.codItem = t.getString("CodItem");
            c.codCount = Math.max(0, t.getInt("CodCnt"));
            c.time = t.getLong("Time");
         }
         return c;
      }
   }

   public static final class CodPayout {
      public String itemId;
      public int count;

      public CodPayout(String itemId, int count) {
         this.itemId = itemId;
         this.count = count;
      }
   }
}
