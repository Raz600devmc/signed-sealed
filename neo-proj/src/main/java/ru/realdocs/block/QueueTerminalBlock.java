package ru.realdocs.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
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
import ru.realdocs.blockentity.QueueDisplayBE;
import ru.realdocs.server.QueueService;

/** Electronic Queue Ticket Dispenser Kiosk: citizens press to get a numbered queue ticket! */
public class QueueTerminalBlock extends OfficeBlock implements EntityBlock {
   public static final com.mojang.serialization.MapCodec<QueueTerminalBlock> CODEC = simpleCodec(QueueTerminalBlock::new);
   @Override
   protected com.mojang.serialization.MapCodec<QueueTerminalBlock> codec() { return CODEC; }

   public QueueTerminalBlock(Properties p) {
      super(p, 3.0, 0.0, 3.0, 13.0, 16.0, 13.0);
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new QueueDisplayBE(pos, state);
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      BlockState st = super.getStateForPlacement(ctx);
      if (st == null) return null;
      return MultiPartBlock.canPlaceSpan(ctx.getLevel(), ctx.getClickedPos(), st.getValue(FACING), 1, 2) ? st : null;
   }

   @Override
   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide) {
         MultiPartBlock.placeSpan(level, pos, state.getValue(FACING), 1, 2, MultiPartBlock.KIND_KIOSK);
         if (placer instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof QueueDisplayBE be) {
            be.claim(sp);
         }
      }
   }

   @Override
   protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.is(newState.getBlock()) && !level.isClientSide) {
         MultiPartBlock.clearSpan(level, pos, state.getValue(FACING), 1, 2);
      }
      super.onRemove(state, level, pos, newState, moving);
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (!level.isClientSide && player instanceof ServerPlayer sp) {
         QueueService.useTerminal(sp, pos);
      }
      return InteractionResult.sidedSuccess(level.isClientSide);
   }
}
