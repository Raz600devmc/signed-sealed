package ru.realdocs.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.ModEntities;

/** Lightweight pointer BlockEntity for invisible multi-block structure parts (2x2 Parcel Locker, Newsstand, Queue Kiosk & LED Display). */
public class MultiPartBE extends BlockEntity {
   public BlockPos masterPos = BlockPos.ZERO;

   public MultiPartBE(BlockPos pos, BlockState state) {
      super(ModEntities.MULTI_PART.get(), pos, state);
   }

   @Override
   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putLong("Master", this.masterPos.asLong());
   }

   @Override
   public void load(CompoundTag tag) {
      super.load(tag);
      this.masterPos = BlockPos.of(tag.getLong("Master"));
   }
}
