package ru.realdocs.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import ru.realdocs.ModSounds;
import ru.realdocs.blockentity.AlarmBE;
import ru.realdocs.server.CheckpointService;

/**
 * Wall-mounted checkpoint alarm beacon and siren.
 * Can be toggled by hand, powered by redstone, or triggered automatically by a Border Guard NPC.
 */
public class AlarmBlock extends OfficeBlock implements EntityBlock {
   public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

   public AlarmBlock(Properties p) {
      super(p, 3.5, 3.0, 9.5, 12.5, 13.0, 16.0);
      this.registerDefaultState(this.defaultBlockState().setValue(ACTIVE, false));
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> b) {
      super.createBlockStateDefinition(b);
      b.add(new Property[]{ACTIVE});
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      Direction face = ctx.getClickedFace();
      Direction f = face.getAxis().isHorizontal() ? face : ctx.getHorizontalDirection().getOpposite();
      return this.defaultBlockState().setValue(FACING, f);
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new AlarmBE(pos, state);
   }

   @Override
   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide && placer instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof AlarmBE be) {
         be.claim(sp);
      }
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (hand == InteractionHand.MAIN_HAND && !level.isClientSide && player instanceof ServerPlayer sp) {
         CheckpointService.useAlarm(sp, pos);
      }
      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   @Override
   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
      if (!level.isClientSide && level instanceof ServerLevel sl) {
         // Avoid self-loop if another block reacts to us: only check direct external power
         boolean powered = hasExternalPower(level, pos, state);
         AlarmBE be = level.getBlockEntity(pos) instanceof AlarmBE a ? a : null;
         boolean timerOn = be != null && be.until > level.getGameTime();
         boolean want = powered || (be != null && be.manual) || timerOn;
         if (want != state.getValue(ACTIVE)) {
            setActive(sl, pos, state, want);
         }
      }
   }

   private static boolean hasExternalPower(Level level, BlockPos pos, BlockState state) {
      for (Direction d : Direction.values()) {
         BlockPos np = pos.relative(d);
         BlockState ns = level.getBlockState(np);
         if (!(ns.getBlock() instanceof AlarmBlock) && level.getSignal(np, d) > 0) {
            return true;
         }
      }
      return false;
   }

   @Override
   public boolean isSignalSource(BlockState state) {
      return true;
   }

   @Override
   public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction dir) {
      return state.getValue(ACTIVE) ? 15 : 0;
   }

   @Override
   public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction dir) {
      return state.getValue(ACTIVE) && dir == state.getValue(FACING) ? 15 : 0;
   }

   @Override
   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
      if (!state.is(newState.getBlock()) && state.getValue(ACTIVE)) {
         notifyNeighbors(level, pos, state);
      }
      super.onRemove(state, level, pos, newState, moved);
   }

   private static void notifyNeighbors(Level level, BlockPos pos, BlockState state) {
      level.updateNeighborsAt(pos, state.getBlock());
      level.updateNeighborsAt(pos.relative(state.getValue(FACING).getOpposite()), state.getBlock());
   }

   @Override
   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if (!state.getValue(ACTIVE)) {
         return;
      }
      AlarmBE be = level.getBlockEntity(pos) instanceof AlarmBE a ? a : null;
      boolean powered = hasExternalPower(level, pos, state);
      boolean manual = be != null && be.manual;
      boolean timerOn = be != null && be.until > level.getGameTime();
      if (!powered && !manual && !timerOn) {
         if (be != null) {
            be.until = 0L;
            be.setChanged();
         }
         setActive(level, pos, state, false);
         return;
      }
      level.playSound(null, pos, (SoundEvent)ModSounds.ALARM.get(), SoundSource.BLOCKS, 1.35F, 1.0F);
      level.scheduleTick(pos, this, 28);
   }

   public static void setActive(ServerLevel level, BlockPos pos, BlockState state, boolean active) {
      if (state.getValue(ACTIVE) != active) {
         BlockState ns = state.setValue(ACTIVE, active);
         level.setBlock(pos, ns, 3);
         notifyNeighbors(level, pos, ns);
         if (active) {
            level.playSound(null, pos, (SoundEvent)ModSounds.ALARM.get(), SoundSource.BLOCKS, 1.35F, 1.0F);
            level.scheduleTick(pos, state.getBlock(), 28);
         }
      }
   }

   /** Triggers the alarm siren & flashing beacon for {@code seconds}. */
   public static void trigger(ServerLevel level, BlockPos pos, int seconds) {
      BlockState state = level.getBlockState(pos);
      if (state.getBlock() instanceof AlarmBlock) {
         int ticks = Math.max(2, seconds) * 20;
         if (level.getBlockEntity(pos) instanceof AlarmBE be) {
            be.until = Math.max(be.until, level.getGameTime() + ticks);
            be.setChanged();
         }
         if (!state.getValue(ACTIVE)) {
            setActive(level, pos, state, true);
         } else {
            level.playSound(null, pos, (SoundEvent)ModSounds.ALARM.get(), SoundSource.BLOCKS, 1.35F, 1.0F);
         }
      }
   }
}
