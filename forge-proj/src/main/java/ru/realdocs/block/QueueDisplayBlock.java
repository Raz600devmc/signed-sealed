package ru.realdocs.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;
import ru.realdocs.blockentity.QueueDisplayBE;
import ru.realdocs.server.QueueService;

/** Wall-mounted LED Electronic Queue Board showing the active ticket number and window number. */
public class QueueDisplayBlock extends OfficeBlock implements EntityBlock {
   public QueueDisplayBlock(Properties p) {
      super(p, 0.5, 4.0, 12.0, 15.5, 13.5, 16.0);
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new QueueDisplayBE(pos, state);
   }

   @Override
   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide && placer instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof QueueDisplayBE be) {
         be.claim(sp);
      }
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand == InteractionHand.MAIN_HAND && !level.isClientSide && player instanceof ServerPlayer sp) {
         QueueService.useDisplay(sp, pos);
      }
      return InteractionResult.sidedSuccess(level.isClientSide);
   }
}
