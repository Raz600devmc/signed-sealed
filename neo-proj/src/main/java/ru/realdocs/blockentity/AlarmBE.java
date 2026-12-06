package ru.realdocs.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.ModEntities;

/** Wall-mounted checkpoint alarm beacon: stores manual latch and auto-shutoff timer. */
public class AlarmBE extends OfficeBE {
   public boolean manual;
   public long until;

   public AlarmBE(BlockPos pos, BlockState state) {
      super(ModEntities.ALARM.get(), pos, state);
   }

   @Override
   protected void writeData(CompoundTag t, HolderLookup.Provider reg) {
      t.putBoolean("Manual", this.manual);
      t.putLong("Until", this.until);
   }

   @Override
   protected void readData(CompoundTag t, HolderLookup.Provider reg) {
      this.manual = t.getBoolean("Manual");
      this.until = t.getLong("Until");
   }
}
