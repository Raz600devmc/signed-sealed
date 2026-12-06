package ru.realdocs.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;
import ru.realdocs.blockentity.DeskBE;
import ru.realdocs.server.CheckpointService;

/** Inspector's desk with 4 visible stamp slots and 6 visible paper slots on the tabletop (NeoForge 1.21.1). */
public class InspectorDeskBlock extends OfficeBlock implements EntityBlock {
   public InspectorDeskBlock(Properties p) {
      super(p, 0.0, 0.0, 0.5, 16.0, 14.0, 15.5);
   }

   @Override
   protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
      return simpleCodec(InspectorDeskBlock::new);
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new DeskBE(pos, state);
   }

   @Override
   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide && placer instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof DeskBE be) {
         be.claim(sp);
      }
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (!level.isClientSide && player instanceof ServerPlayer sp) {
         CheckpointService.useDesk(sp, pos);
      }
      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   @Override
   protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.is(newState.getBlock())) {
         if (level.getBlockEntity(pos) instanceof DeskBE be) {
            for (int i = 0; i < DeskBE.STAMP_SLOTS; i++) {
               if (!be.stamps[i].isEmpty()) {
                  Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, be.stamps[i]);
                  be.stamps[i] = ItemStack.EMPTY;
               }
            }
            for (ItemStack s : be.papers) {
               if (!s.isEmpty()) {
                  Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, s);
               }
            }
            be.papers.clear();
         }
         super.onRemove(state, level, pos, newState, moving);
      }
   }
}
