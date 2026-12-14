package ru.realdocs.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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
   protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
      super.saveAdditional(tag, reg);
      tag.putLong("Master", this.masterPos.asLong());
   }

   @Override
   protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
      super.loadAdditional(tag, reg);
      this.masterPos = BlockPos.of(tag.getLong("Master"));
   }

   @Override
   public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
      CompoundTag tag = new CompoundTag();
      tag.putLong("Master", this.masterPos.asLong());
      return tag;
   }

   @Override
   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }
}
