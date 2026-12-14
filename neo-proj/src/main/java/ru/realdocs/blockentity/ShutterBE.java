package ru.realdocs.blockentity;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.ModEntities;
import ru.realdocs.block.ShutterWindowBlock;

/** Border checkpoint shutter window: holds one document/passport/letter on the pass-through tray + thread-safe intercom state. */
public class ShutterBE extends OfficeBE {
   public static final class ShutterSnapshot {
      public final BlockPos pos;
      public final Direction facing;
      public final boolean open;
      public final boolean intercom;

      public ShutterSnapshot(BlockPos pos, Direction facing, boolean open, boolean intercom) {
         this.pos = pos.immutable();
         this.facing = facing;
         this.open = open;
         this.intercom = intercom;
      }
   }

   private static final Map<ResourceKey<Level>, ConcurrentHashMap<BlockPos, ShutterSnapshot>> LOADED = new ConcurrentHashMap<>();

   public ItemStack tray = ItemStack.EMPTY;
   public boolean redstoneClosed;
   public boolean intercom;
   public long lastBellTick;

   public ShutterBE(BlockPos pos, BlockState state) {
      super(ModEntities.SHUTTER.get(), pos, state);
   }

   public static Set<BlockPos> loadedIn(ResourceKey<Level> dim) {
      ConcurrentHashMap<BlockPos, ShutterSnapshot> m = LOADED.get(dim);
      return m == null ? Collections.emptySet() : m.keySet();
   }

   /** Lock-free snapshot collection safe to read from Simple Voice Chat's off-thread UDP pipeline. */
   public static Collection<ShutterSnapshot> loadedSnapshots(ResourceKey<Level> dim) {
      ConcurrentHashMap<BlockPos, ShutterSnapshot> m = LOADED.get(dim);
      return m == null ? Collections.emptyList() : m.values();
   }

   public void publishSnapshot() {
      if (this.level != null && !this.level.isClientSide) {
         BlockState st = this.getBlockState();
         Direction f = st.hasProperty(ShutterWindowBlock.FACING) ? st.getValue(ShutterWindowBlock.FACING) : Direction.NORTH;
         boolean open = !st.hasProperty(ShutterWindowBlock.OPEN) || st.getValue(ShutterWindowBlock.OPEN);
         LOADED.computeIfAbsent(this.level.dimension(), k -> new ConcurrentHashMap<>())
            .put(this.worldPosition.immutable(), new ShutterSnapshot(this.worldPosition, f, open, this.intercom));
      }
   }

   private void unpublishSnapshot() {
      if (this.level != null && !this.level.isClientSide) {
         ConcurrentHashMap<BlockPos, ShutterSnapshot> m = LOADED.get(this.level.dimension());
         if (m != null) {
            m.remove(this.worldPosition);
         }
      }
   }

   @Override
   public void setLevel(Level level) {
      super.setLevel(level);
      this.publishSnapshot();
   }

   @Override
   public void setBlockState(BlockState state) {
      super.setBlockState(state);
      this.publishSnapshot();
   }

   @Override
   public void sync() {
      this.publishSnapshot();
      super.sync();
   }

   @Override
   public void setRemoved() {
      this.unpublishSnapshot();
      super.setRemoved();
   }

   @Override
   public void onChunkUnloaded() {
      this.unpublishSnapshot();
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
      this.publishSnapshot();
   }
}
