package ru.realdocs.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.ModEntities;

/** Border checkpoint shutter window: holds one document/passport/letter on the pass-through tray. */
public class ShutterBE extends OfficeBE {
   public ItemStack tray = ItemStack.EMPTY;
   public boolean redstoneClosed;

   public ShutterBE(BlockPos pos, BlockState state) {
      super(ModEntities.SHUTTER.get(), pos, state);
   }

   @Override
   public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
      CompoundTag t = super.getUpdateTag(reg);
      if (!this.tray.isEmpty()) {
         t.put("Tray", this.tray.saveOptional(reg));
      }
      return t;
   }

   @Override
   protected void loadAdditional(CompoundTag t, HolderLookup.Provider reg) {
      super.loadAdditional(t, reg);
      if (t.contains("ClientOnly")) {
         this.tray = t.contains("Tray", 10) ? ItemStack.parseOptional(reg, t.getCompound("Tray")) : ItemStack.EMPTY;
      }
   }

   @Override
   protected void writeData(CompoundTag t, HolderLookup.Provider reg) {
      if (!this.tray.isEmpty()) {
         t.put("Tray", this.tray.saveOptional(reg));
      }
      t.putBoolean("RsClosed", this.redstoneClosed);
   }

   @Override
   protected void readData(CompoundTag t, HolderLookup.Provider reg) {
      this.tray = t.contains("Tray", 10) ? ItemStack.parseOptional(reg, t.getCompound("Tray")) : ItemStack.EMPTY;
      this.redstoneClosed = t.getBoolean("RsClosed");
   }
}
