package ru.realdocs.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;
import ru.realdocs.blockentity.ParcelLockerBE;
import ru.realdocs.server.ParcelLockerService;

/** Self-service Postal Parcel Locker (Postamat) block. */
public class ParcelLockerBlock extends OfficeBlock implements EntityBlock {
   public static final com.mojang.serialization.MapCodec<ParcelLockerBlock> CODEC = simpleCodec(ParcelLockerBlock::new);
   @Override
   protected com.mojang.serialization.MapCodec<ParcelLockerBlock> codec() { return CODEC; }

   public ParcelLockerBlock(Properties p) {
      super(p, 0.5, 0.0, 1.0, 15.5, 16.0, 15.0);
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new ParcelLockerBE(pos, state);
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      BlockState st = super.getStateForPlacement(ctx);
      if (st == null) return null;
      return MultiPartBlock.canPlaceSpan(ctx.getLevel(), ctx.getClickedPos(), st.getValue(FACING), 2, 2) ? st : null;
   }

   @Override
   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide) {
         MultiPartBlock.placeSpan(level, pos, state.getValue(FACING), 2, 2, MultiPartBlock.KIND_CABINET);
         if (placer instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof ParcelLockerBE be) {
            be.claim(sp);
         }
      }
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (!level.isClientSide && player instanceof ServerPlayer sp) {
         ParcelLockerService.open(sp, pos);
      }
      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   @Override
   protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.is(newState.getBlock())) {
         if (!level.isClientSide) {
            MultiPartBlock.clearSpan(level, pos, state.getValue(FACING), 2, 2);
         }
         if (level.getBlockEntity(pos) instanceof ParcelLockerBE be) {
            for (ParcelLockerBE.Cell c : be.cells) {
               if (!c.item.isEmpty()) {
                  Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, c.item);
                  c.clear();
               }
            }
         }
      }
      super.onRemove(state, level, pos, newState, moving);
   }
}
