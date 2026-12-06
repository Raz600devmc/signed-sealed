package ru.realdocs.blockentity;

import net.minecraft.core.BlockPos;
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
   protected void writeClient(CompoundTag t) {
      if (!this.tray.isEmpty()) {
         t.put("Tray", this.tray.save(new CompoundTag()));
      }
   }

   @Override
   protected void readClient(CompoundTag t) {
      this.tray = t.contains("Tray", 10) ? ItemStack.of(t.getCompound("Tray")) : ItemStack.EMPTY;
   }

   @Override
   protected void writeData(CompoundTag t) {
      if (!this.tray.isEmpty()) {
         t.put("Tray", this.tray.save(new CompoundTag()));
      }
      t.putBoolean("RsClosed", this.redstoneClosed);
   }

   @Override
   protected void readData(CompoundTag t) {
      this.tray = t.contains("Tray", 10) ? ItemStack.of(t.getCompound("Tray")) : ItemStack.EMPTY;
      this.redstoneClosed = t.getBoolean("RsClosed");
   }
}
