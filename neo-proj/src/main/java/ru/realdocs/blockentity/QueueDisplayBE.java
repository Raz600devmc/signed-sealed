package ru.realdocs.blockentity;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.ModEntities;

/**
 * Wall-mounted Electronic Queue LED Display Board (also stores channel & window label for Queue Terminals).
 */
public class QueueDisplayBE extends OfficeBE {
   private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED = new ConcurrentHashMap<>();

   public String queueId = "A";
   public String windowNo = "01";
   public int currentNum = 0;
   public String currentWin = "01";
   public long flashUntil = 0L;

   public QueueDisplayBE(BlockPos pos, BlockState state) {
      super(ModEntities.QUEUE_DISPLAY.get(), pos, state);
   }

   public static Set<BlockPos> loadedIn(ResourceKey<Level> dim) {
      return LOADED.get(dim);
   }

   @Override
   public void setLevel(Level level) {
      super.setLevel(level);
      if (level != null && !level.isClientSide) {
         LOADED.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(this.worldPosition.immutable());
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

   @Override
   protected void writeClient(CompoundTag t) {
      t.putString("Q", this.queueId);
      t.putString("W", this.currentWin);
      t.putInt("N", this.currentNum);
      t.putLong("Flash", this.flashUntil);
   }

   @Override
   protected void readClient(CompoundTag t) {
      this.queueId = t.contains("Q") ? t.getString("Q") : "A";
      this.currentWin = t.contains("W") ? t.getString("W") : "01";
      this.currentNum = t.getInt("N");
      this.flashUntil = t.getLong("Flash");
   }

   @Override
   protected void writeData(CompoundTag t, HolderLookup.Provider reg) {
      t.putString("Q", this.queueId);
      t.putString("WinNo", this.windowNo);
      t.putInt("N", this.currentNum);
      t.putString("W", this.currentWin);
   }

   @Override
   protected void readData(CompoundTag t, HolderLookup.Provider reg) {
      this.queueId = t.contains("Q") && !t.getString("Q").isBlank() ? t.getString("Q") : "A";
      this.windowNo = t.contains("WinNo") && !t.getString("WinNo").isBlank() ? t.getString("WinNo") : "01";
      this.currentNum = t.getInt("N");
      this.currentWin = t.contains("W") && !t.getString("W").isBlank() ? t.getString("W") : this.windowNo;
   }
}
