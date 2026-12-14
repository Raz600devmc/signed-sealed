package ru.realdocs.blockentity;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.ModEntities;

/** Border checkpoint shutter window: holds one document/passport/letter on the pass-through tray + intercom state. */
public class ShutterBE extends OfficeBE {
   private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED = new ConcurrentHashMap<>();

   public ItemStack tray = ItemStack.EMPTY;
   public boolean redstoneClosed;
   public boolean intercom;
   public long lastBellTick;

   public ShutterBE(BlockPos pos, BlockState state) {
      super(ModEntities.SHUTTER.get(), pos, state);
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
         if (s != null) {
            s.remove(this.worldPosition);
         }
      }
      super.setRemoved();
   }

   @Override
   public void onChunkUnloaded() {
      if (this.level != null && !this.level.isClientSide) {
         Set<BlockPos> s = LOADED.get(this.level.dimension());
         if (s != null) {
            s.remove(this.worldPosition);
         }
      }
      super.onChunkUnloaded();
   }

   @Override
   public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
      CompoundTag t = super.getUpdateTag(reg);
      if (!this.tray.isEmpty()) {
         t.put("Tray", this.tray.saveOptional(reg));
      }
      t.putBoolean("Intercom", this.intercom);
      return t;
   }

   @Override
   protected void loadAdditional(CompoundTag t, HolderLookup.Provider reg) {
      super.loadAdditional(t, reg);
      if (t.contains("ClientOnly")) {
         this.tray = t.contains("Tray", 10) ? ItemStack.parseOptional(reg, t.getCompound("Tray")) : ItemStack.EMPTY;
         this.intercom = t.getBoolean("Intercom");
      }
   }

   @Override
   protected void writeData(CompoundTag t, HolderLookup.Provider reg) {
      if (!this.tray.isEmpty()) {
         t.put("Tray", this.tray.saveOptional(reg));
      }
      t.putBoolean("RsClosed", this.redstoneClosed);
      t.putBoolean("Intercom", this.intercom);
   }

   @Override
   protected void readData(CompoundTag t, HolderLookup.Provider reg) {
      this.tray = t.contains("Tray", 10) ? ItemStack.parseOptional(reg, t.getCompound("Tray")) : ItemStack.EMPTY;
      this.redstoneClosed = t.getBoolean("RsClosed");
      this.intercom = t.getBoolean("Intercom");
   }
}
