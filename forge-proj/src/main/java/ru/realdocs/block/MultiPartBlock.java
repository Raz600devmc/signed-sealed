package ru.realdocs.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import ru.realdocs.ModBlocks;
import ru.realdocs.blockentity.MultiPartBE;
import ru.realdocs.server.NewsstandService;
import ru.realdocs.server.ParcelLockerService;
import ru.realdocs.server.QueueService;

/**
 * Universal invisible structural part block for multi-block office furniture & displays
 * (2x2 Parcel Locker, 2x2 Press Newsstand, 1x2 Queue Kiosk, and 2x1 / 3x1 / 2x2 LED Queue Displays).
 * Provides real collision/selection across every cell and forwards clicks & breaking cleanly to the master block.
 */
public class MultiPartBlock extends Block implements EntityBlock {
   public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
   /** 0 = full cabinet (locker/newsstand), 1 = thin wall board (queue_display), 2 = slim kiosk top (queue_terminal). */
   public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 2);

   public static final int KIND_CABINET = 0;
   public static final int KIND_DISPLAY = 1;
   public static final int KIND_KIOSK = 2;

   private static final VoxelShape[][] SHAPES = new VoxelShape[3][4];

   static {
      for (Direction d : Direction.Plane.HORIZONTAL) {
         int i = d.get2DDataValue();
         SHAPES[KIND_CABINET][i] = OfficeBlock.box(d, 0.0, 0.0, 0.5, 16.0, 16.0, 15.0);
         SHAPES[KIND_DISPLAY][i] = OfficeBlock.box(d, 0.0, 1.0, 12.0, 16.0, 15.5, 16.0);
         SHAPES[KIND_KIOSK][i] = OfficeBlock.box(d, 2.5, 0.0, 2.5, 13.5, 13.5, 13.5);
      }
   }

   public MultiPartBlock(Properties props) {
      super(props);
      this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(KIND, 0));
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> b) {
      b.add(FACING, KIND);
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new MultiPartBE(pos, state);
   }

   @Override
   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.INVISIBLE;
   }

   @Override
   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return SHAPES[state.getValue(KIND)][state.getValue(FACING).get2DDataValue()];
   }

   @Override
   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return this.getShape(state, level, pos, ctx);
   }

   private static BlockPos masterOf(BlockGetter level, BlockPos pos) {
      if (level.getBlockEntity(pos) instanceof MultiPartBE be && !be.masterPos.equals(BlockPos.ZERO)) {
         return be.masterPos;
      }
      return null;
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand == InteractionHand.MAIN_HAND && !level.isClientSide && player instanceof ServerPlayer sp) {
         BlockPos master = masterOf(level, pos);
         if (master != null) {
            Block b = level.getBlockState(master).getBlock();
            if (b instanceof ParcelLockerBlock) {
               ParcelLockerService.open(sp, master);
            } else if (b instanceof NewsstandBlock) {
               NewsstandService.interact(sp, master);
            } else if (b instanceof QueueTerminalBlock) {
               QueueService.useTerminal(sp, master);
            } else if (b instanceof QueueDisplayBlock) {
               QueueService.useDisplay(sp, master);
            }
         }
      }
      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   @Override
   public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
      BlockPos master = masterOf(level, pos);
      if (master != null) {
         if (level.getBlockEntity(master) instanceof ru.realdocs.blockentity.OfficeBE obe && obe.protectedFrom(player)) {
            return 0.0F;
         }
         BlockState ms = level.getBlockState(master);
         if (!(ms.getBlock() instanceof MultiPartBlock) && !ms.isAir()) {
            return ms.getDestroyProgress(player, level, master);
         }
      }
      return super.getDestroyProgress(state, player, level, pos);
   }

   @Override
   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide) {
         BlockPos master = masterOf(level, pos);
         if (master != null && !master.equals(pos)) {
            if (level.getBlockEntity(master) instanceof ru.realdocs.blockentity.OfficeBE obe && obe.protectedFrom(player)) {
               return;
            }
            BlockState ms = level.getBlockState(master);
            if (!(ms.getBlock() instanceof MultiPartBlock) && !ms.isAir()) {
               level.destroyBlock(master, !player.isCreative());
            }
         }
      }
      super.playerWillDestroy(level, pos, state, player);
   }

   @Override
   public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
      BlockPos master = masterOf(level, pos);
      if (master != null) {
         BlockState ms = level.getBlockState(master);
         if (!(ms.getBlock() instanceof MultiPartBlock) && !ms.isAir()) {
            return ms.getBlock().getCloneItemStack(ms, target, level, master, player);
         }
      }
      return ItemStack.EMPTY;
   }

   // ---------------- Static Multi-Block Span Helpers ----------------

   /** Width extends to the viewer's RIGHT = facing.getCounterClockWise(); height extends UP. */
   public static BlockPos cellPos(BlockPos origin, Direction facing, int dx, int dy) {
      Direction right = facing.getCounterClockWise();
      return origin.relative(right, dx).above(dy);
   }

   public static boolean canPlaceSpan(Level level, BlockPos origin, Direction facing, int width, int height) {
      for (int dx = 0; dx < width; dx++) {
         for (int dy = 0; dy < height; dy++) {
            if (dx == 0 && dy == 0) continue;
            BlockPos p = cellPos(origin, facing, dx, dy);
            if (!level.isInWorldBounds(p)) return false;
            BlockState st = level.getBlockState(p);
            if (!st.canBeReplaced()) return false;
         }
      }
      return true;
   }

   public static boolean canResizeSpan(Level level, BlockPos origin, Direction facing, int newW, int newH) {
      for (int dx = 0; dx < newW; dx++) {
         for (int dy = 0; dy < newH; dy++) {
            if (dx == 0 && dy == 0) continue;
            BlockPos p = cellPos(origin, facing, dx, dy);
            if (!level.isInWorldBounds(p)) return false;
            BlockState st = level.getBlockState(p);
            if (st.getBlock() instanceof MultiPartBlock) {
               BlockPos m = masterOf(level, p);
               if (origin.equals(m)) continue;
               return false;
            }
            if (!st.canBeReplaced()) return false;
         }
      }
      return true;
   }

   public static void placeSpan(Level level, BlockPos origin, Direction facing, int width, int height, int kind) {
      BlockState part = ModBlocks.MULTI_PART.get().defaultBlockState()
         .setValue(FACING, facing)
         .setValue(KIND, Math.max(0, Math.min(2, kind)));
      for (int dx = 0; dx < width; dx++) {
         for (int dy = 0; dy < height; dy++) {
            if (dx == 0 && dy == 0) continue;
            BlockPos p = cellPos(origin, facing, dx, dy);
            level.setBlock(p, part, 3);
            if (level.getBlockEntity(p) instanceof MultiPartBE be) {
               be.masterPos = origin.immutable();
               be.setChanged();
               level.sendBlockUpdated(p, part, part, 3);
            }
         }
      }
   }

   public static void clearSpan(Level level, BlockPos origin, Direction facing, int maxW, int maxH) {
      for (int dx = 0; dx < maxW; dx++) {
         for (int dy = 0; dy < maxH; dy++) {
            if (dx == 0 && dy == 0) continue;
            BlockPos p = cellPos(origin, facing, dx, dy);
            if (level.getBlockState(p).getBlock() instanceof MultiPartBlock) {
               BlockPos m = masterOf(level, p);
               if (m == null || origin.equals(m)) {
                  level.removeBlock(p, false);
               }
            }
         }
      }
   }

   public static void resizeSpan(Level level, BlockPos origin, Direction facing, int oldW, int oldH, int newW, int newH, int kind) {
      clearSpan(level, origin, facing, Math.max(oldW, newW), Math.max(oldH, newH));
      placeSpan(level, origin, facing, newW, newH, kind);
   }
}
