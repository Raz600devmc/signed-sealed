package ru.realdocs.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import ru.realdocs.ModSounds;
import ru.realdocs.blockentity.ShutterBE;
import ru.realdocs.server.CheckpointService;

/**
 * Papers, Please style border checkpoint window:
 * rolling steel shutter (open/closed) + pass-through counter tray for handing documents across.
 */
public class ShutterWindowBlock extends OfficeBlock implements EntityBlock {
   public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
   private static final VoxelShape[] SHAPE_OPEN = new VoxelShape[4];
   private static final VoxelShape[] SHAPE_CLOSED = new VoxelShape[4];

   static {
      for (Direction d : Direction.Plane.HORIZONTAL) {
         int i = d.get2DDataValue();
         VoxelShape sill = box(d, 0.0, 0.0, 1.0, 16.0, 2.5, 15.0);
         VoxelShape hood = box(d, 0.0, 13.0, 3.5, 16.0, 16.0, 12.5);
         VoxelShape left = box(d, 0.0, 2.0, 4.5, 2.0, 13.5, 11.5);
         VoxelShape right = box(d, 14.0, 2.0, 4.5, 16.0, 13.5, 11.5);
         SHAPE_OPEN[i] = Shapes.or(sill, hood, left, right);
         SHAPE_CLOSED[i] = Shapes.or(sill, hood, left, right, box(d, 1.5, 2.0, 7.0, 14.5, 13.5, 9.0));
      }
   }

   public ShutterWindowBlock(Properties p) {
      super(p, 0.0, 0.0, 1.0, 16.0, 16.0, 15.0);
      this.registerDefaultState(this.defaultBlockState().setValue(OPEN, true));
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> b) {
      super.createBlockStateDefinition(b);
      b.add(new Property[]{OPEN});
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new ShutterBE(pos, state);
   }

   @Override
   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      int i = state.getValue(FACING).get2DDataValue();
      return state.getValue(OPEN) ? SHAPE_OPEN[i] : SHAPE_CLOSED[i];
   }

   @Override
   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      int i = state.getValue(FACING).get2DDataValue();
      // Even when open, a player cannot crawl through the pass-through window (like a real booth),
      // while items/view pass freely; closed seals it completely.
      return SHAPE_CLOSED[i];
   }

   @Override
   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide && placer instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof ShutterBE be) {
         be.claim(sp);
         be.publishSnapshot();
      }
   }

   /** Returns true if the player clicked the right-hand intercom pillar (speaker grille & call button). */
   public static boolean isIntercomHit(BlockState state, BlockPos pos, BlockHitResult hit) {
      if (hit == null) return false;
      double lx = hit.getLocation().x - pos.getX();
      double ly = hit.getLocation().y - pos.getY();
      double lz = hit.getLocation().z - pos.getZ();
      if (ly < 0.14 || ly > 0.84) return false;
      Direction f = state.getValue(FACING);
      double mx = switch (f) {
         case NORTH -> lx;
         case SOUTH -> 1.0 - lx;
         case EAST -> lz;
         case WEST -> 1.0 - lz;
         default -> lx;
      };
      return mx <= 0.22;
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand == InteractionHand.MAIN_HAND && !level.isClientSide && player instanceof ServerPlayer sp) {
         CheckpointService.useShutter(sp, pos, hit);
      }
      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   @Override
   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
      if (!level.isClientSide && level.getBlockEntity(pos) instanceof ShutterBE be) {
         boolean powered = level.hasNeighborSignal(pos);
         if (powered && !be.redstoneClosed) {
            be.redstoneClosed = true;
            be.setChanged();
            setOpen(level, pos, state, false);
         } else if (!powered && be.redstoneClosed) {
            be.redstoneClosed = false;
            be.setChanged();
            setOpen(level, pos, state, true);
         }
      }
   }

   public static void setOpen(Level level, BlockPos pos, BlockState state, boolean open) {
      if (state.getBlock() instanceof ShutterWindowBlock && state.getValue(OPEN) != open) {
         level.setBlock(pos, state.setValue(OPEN, open), 3);
         if (level.getBlockEntity(pos) instanceof ShutterBE be) {
            be.publishSnapshot();
         }
         level.playSound(null, pos, (SoundEvent)ModSounds.SHUTTER.get(), SoundSource.BLOCKS, 0.9F, open ? 1.08F : 0.92F);
      }
   }

   @Override
   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.is(newState.getBlock())) {
         if (level.getBlockEntity(pos) instanceof ShutterBE be && !be.tray.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, be.tray);
            be.tray = ItemStack.EMPTY;
         }
         super.onRemove(state, level, pos, newState, moving);
      }
   }
}
