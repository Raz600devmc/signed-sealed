package ru.realdocs.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;
import ru.realdocs.blockentity.QueueDisplayBE;
import ru.realdocs.server.QueueService;

/**
 * Resizable Wall-Mounted LED Electronic Queue Display Board (1x1, 2x1, 3x1, or 2x2 hall board).
 * Defaults to 2x1 when space to the right is free, otherwise 1x1; Shift+Right-Click opens full Config GUI!
 */
public class QueueDisplayBlock extends OfficeBlock implements EntityBlock {
   public static final com.mojang.serialization.MapCodec<QueueDisplayBlock> CODEC = simpleCodec(QueueDisplayBlock::new);
   @Override
   protected com.mojang.serialization.MapCodec<QueueDisplayBlock> codec() { return CODEC; }

   public QueueDisplayBlock(Properties p) {
      super(p, 0.0, 1.0, 12.0, 16.0, 15.5, 16.0);
   }

   @Override
   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.ENTITYBLOCK_ANIMATED;
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new QueueDisplayBE(pos, state);
   }

   @Override
   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide && level.getBlockEntity(pos) instanceof QueueDisplayBE be) {
         if (placer instanceof ServerPlayer sp) {
            be.claim(sp);
         }
         Direction facing = state.getValue(FACING);
         if (MultiPartBlock.canPlaceSpan(level, pos, facing, 2, 1)) {
            be.boardW = 2;
            be.boardH = 1;
            MultiPartBlock.placeSpan(level, pos, facing, 2, 1, MultiPartBlock.KIND_DISPLAY);
         } else {
            be.boardW = 1;
            be.boardH = 1;
         }
         be.sync();
      }
   }

   @Override
   protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.is(newState.getBlock()) && !level.isClientSide) {
         MultiPartBlock.clearSpan(level, pos, state.getValue(FACING), 3, 2);
      }
      super.onRemove(state, level, pos, newState, moving);
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (!level.isClientSide && player instanceof ServerPlayer sp) {
         QueueService.useDisplay(sp, pos);
      }
      return InteractionResult.sidedSuccess(level.isClientSide);
   }
}
