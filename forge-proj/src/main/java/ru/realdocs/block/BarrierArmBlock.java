package ru.realdocs.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import ru.realdocs.server.BarrierService;

/**
 * Invisible dynamic collision span occupied by a BarrierGateBlock's boom arm.
 * Blocks vehicles, horses, minecarts, boats and players when CLOSED; empty collision when OPEN.
 * Clicking the boom arm forwards interaction to the parent BarrierGateBlock pedestal.
 */
public class BarrierArmBlock extends Block {
   public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
   public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
   /** Distance 1..5 from the main BarrierGate pedestal along facing.getClockWise(). */
   public static final IntegerProperty DIST = IntegerProperty.create("dist", 1, 5);

   private static final VoxelShape[] SHAPE_CLOSED = new VoxelShape[4];
   private static final VoxelShape[] COLLISION_CLOSED = new VoxelShape[4];

   static {
      for (Direction d : Direction.Plane.HORIZONTAL) {
         int i = d.get2DDataValue();
         // Outline matches the horizontal boom bar at y=11..15
         SHAPE_CLOSED[i] = OfficeBlock.box(d, 0.0, 10.5, 6.0, 16.0, 15.0, 10.0);
         // Collision is 1.5 blocks tall (like a fence) so horses & modded vehicles cannot jump or clip over
         COLLISION_CLOSED[i] = OfficeBlock.box(d, 0.0, 0.0, 5.5, 16.0, 24.0, 10.5);
      }
   }

   public BarrierArmBlock(Properties props) {
      super(props);
      this.registerDefaultState(
         this.stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(OPEN, false)
            .setValue(DIST, 1)
      );
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> b) {
      b.add(FACING, OPEN, DIST);
   }

   @Override
   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.INVISIBLE;
   }

   @Override
   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      if (state.getValue(OPEN)) {
         return Shapes.empty();
      }
      return SHAPE_CLOSED[state.getValue(FACING).get2DDataValue()];
   }

   @Override
   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      if (state.getValue(OPEN)) {
         return Shapes.empty();
      }
      return COLLISION_CLOSED[state.getValue(FACING).get2DDataValue()];
   }

   public BlockPos findBase(BlockPos pos, BlockState state) {
      Direction armDir = state.getValue(FACING).getClockWise();
      int dist = state.getValue(DIST);
      return pos.relative(armDir.getOpposite(), dist);
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand == InteractionHand.MAIN_HAND && !level.isClientSide && player instanceof ServerPlayer sp) {
         BlockPos base = this.findBase(pos, state);
         if (level.getBlockState(base).getBlock() instanceof BarrierGateBlock) {
            BarrierService.interact(sp, base);
         }
      }
      return InteractionResult.sidedSuccess(level.isClientSide);
   }
}
