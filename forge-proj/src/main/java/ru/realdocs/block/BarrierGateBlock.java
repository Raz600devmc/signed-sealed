package ru.realdocs.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import ru.realdocs.ModBlocks;
import ru.realdocs.ModEntities;
import ru.realdocs.blockentity.BarrierGateBE;
import ru.realdocs.server.BarrierService;

/**
 * Motorized checkpoint barrier gate:
 * - Pedestal block with animated striped boom arm spanning 2..5 blocks across the road.
 * - Supports vanilla mounts (horses, donkeys, camels, boats, minecarts) AND modded vehicles (cars/trucks/planes).
 * - Inspects driver/passenger documents + trunk/saddlebag contraband, or opens via Redstone / NPC guard.
 */
public class BarrierGateBlock extends OfficeBlock implements EntityBlock {
   public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
   /** 0 = idle (amber/off), 1 = allowed (green), 2 = denied (red). */
   public static final IntegerProperty SIGNAL = IntegerProperty.create("signal", 0, 2);

   private static final VoxelShape PEDESTAL = Block.box(3.0, 0.0, 3.0, 13.0, 18.0, 13.0);

   public BarrierGateBlock(Properties props) {
      super(props, 3.0, 0.0, 3.0, 13.0, 16.0, 13.0);
      this.registerDefaultState(this.defaultBlockState().setValue(OPEN, false).setValue(SIGNAL, 0));
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> b) {
      super.createBlockStateDefinition(b);
      b.add(OPEN, SIGNAL);
   }

   @Override
   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return PEDESTAL;
   }

   @Override
   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return PEDESTAL;
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new BarrierGateBE(pos, state);
   }

   @Override
   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      if (type != ModEntities.BARRIER_GATE.get()) {
         return null;
      }
      if (level.isClientSide) {
         return (lvl, p, st, be) -> {
            if (be instanceof BarrierGateBE gate) {
               gate.prevAnim = gate.anim;
               float target = st.getValue(OPEN) ? 1.0F : 0.0F;
               gate.anim += (target - gate.anim) * 0.22F;
               if (Math.abs(target - gate.anim) < 0.004F) {
                  gate.anim = target;
               }
            }
         };
      }
      return (lvl, p, st, be) -> {
         if (be instanceof BarrierGateBE gate && lvl instanceof ServerLevel sl) {
            BarrierService.tick(sl, p, st, gate);
         }
      };
   }

   @Override
   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide && level.getBlockEntity(pos) instanceof BarrierGateBE be) {
         if (placer instanceof ServerPlayer sp) {
            be.claim(sp);
         }
         syncArmBlocks(level, pos, state, be.armLength, state.getValue(OPEN));
      }
   }

   @Override
   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
      if (!state.is(newState.getBlock()) && !level.isClientSide) {
         clearArmBlocks(level, pos, state.getValue(FACING));
      }
      super.onRemove(state, level, pos, newState, isMoving);
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand == InteractionHand.MAIN_HAND && !level.isClientSide && player instanceof ServerPlayer sp) {
         BarrierService.interact(sp, pos);
      }
      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   @Override
   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
      if (!level.isClientSide && level.getBlockEntity(pos) instanceof BarrierGateBE be) {
         boolean powered = level.hasNeighborSignal(pos);
         if (powered != be.redstonePowered) {
            be.redstonePowered = powered;
            if (powered) {
               setOpen(level, pos, state, true, 1);
            } else if (level.getGameTime() >= be.openUntil) {
               setOpen(level, pos, state, false, 0);
            }
         }
      }
   }

   public static void setOpen(Level level, BlockPos pos, BlockState state, boolean open, int signal) {
      if (!(state.getBlock() instanceof BarrierGateBlock)) {
         return;
      }
      boolean changedOpen = state.getValue(OPEN) != open;
      if (changedOpen || state.getValue(SIGNAL) != signal) {
         BlockState next = state.setValue(OPEN, open).setValue(SIGNAL, Math.max(0, Math.min(2, signal)));
         level.setBlock(pos, next, 3);
         int len = level.getBlockEntity(pos) instanceof BarrierGateBE be ? be.armLength : 3;
         syncArmBlocks(level, pos, next, len, open);
         if (changedOpen) {
            level.playSound(
               null, pos,
               (net.minecraft.sounds.SoundEvent)ru.realdocs.ModSounds.BARRIER.get(),
               SoundSource.BLOCKS, 0.85F, open ? 1.06F : 0.90F
            );
         }
      }
   }

   public static void syncArmBlocks(Level level, BlockPos pos, BlockState state, int armLength, boolean open) {
      Direction facing = state.getValue(FACING);
      Direction armDir = facing.getClockWise();
      for (int i = 1; i <= 5; i++) {
         BlockPos p = pos.relative(armDir, i);
         BlockState existing = level.getBlockState(p);
         if (i <= armLength) {
            if (existing.isAir() || existing.getBlock() instanceof BarrierArmBlock) {
               BlockState arm = ModBlocks.BARRIER_ARM.get().defaultBlockState()
                  .setValue(BarrierArmBlock.FACING, facing)
                  .setValue(BarrierArmBlock.OPEN, open)
                  .setValue(BarrierArmBlock.DIST, i);
               if (!existing.equals(arm)) {
                  level.setBlock(p, arm, 3);
               }
            }
         } else if (existing.getBlock() instanceof BarrierArmBlock) {
            level.removeBlock(p, false);
         }
      }
   }

   public static void clearArmBlocks(Level level, BlockPos pos, Direction facing) {
      Direction armDir = facing.getClockWise();
      for (int i = 1; i <= 5; i++) {
         BlockPos p = pos.relative(armDir, i);
         if (level.getBlockState(p).getBlock() instanceof BarrierArmBlock) {
            level.removeBlock(p, false);
         }
      }
   }
}
