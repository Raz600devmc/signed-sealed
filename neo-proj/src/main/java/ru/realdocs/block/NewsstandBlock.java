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
import ru.realdocs.blockentity.NewsstandBE;
import ru.realdocs.server.NewsstandService;

/** Retro Street Newspaper Kiosk / Press Stand block. */
public class NewsstandBlock extends OfficeBlock implements EntityBlock {
   public static final com.mojang.serialization.MapCodec<NewsstandBlock> CODEC = simpleCodec(NewsstandBlock::new);
   @Override
   protected com.mojang.serialization.MapCodec<NewsstandBlock> codec() { return CODEC; }

   public NewsstandBlock(Properties p) {
      super(p, 1.0, 0.0, 2.0, 15.0, 16.0, 14.0);
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new NewsstandBE(pos, state);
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
         if (placer instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof NewsstandBE be) {
            be.claim(sp);
         }
      }
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (!level.isClientSide && player instanceof ServerPlayer sp) {
         NewsstandService.interact(sp, pos);
      }
      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   @Override
   protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.is(newState.getBlock())) {
         if (!level.isClientSide) {
            MultiPartBlock.clearSpan(level, pos, state.getValue(FACING), 2, 2);
         }
         if (level.getBlockEntity(pos) instanceof NewsstandBE be) {
            if (!be.edition.isEmpty() && !be.unlimited && be.stock > 0) {
               int left = be.stock;
               while (left > 0) {
                  int k = Math.min(left, be.edition.getMaxStackSize());
                  Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, be.edition.copyWithCount(k));
                  left -= k;
               }
               be.stock = 0;
            }
            if (be.vaultCount > 0) {
               ru.realdocs.server.FeeUtil.dropCurrency(level, pos, be.priceItem, be.vaultCount);
               be.vaultCount = 0;
            }
         }
      }
      super.onRemove(state, level, pos, newState, moving);
   }
}
