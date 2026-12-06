package ru.realdocs.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import ru.realdocs.L;
import ru.realdocs.ModEntities;
import ru.realdocs.entity.CourierDroneEntity;

/** Deploys a 3D flying postal Courier Drone that delivers envelopes & parcels directly to players. */
public class CourierDroneItem extends Item {
   public CourierDroneItem(Properties props) {
      super(props);
   }

   @Override
   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      }
      if (!(level instanceof ServerLevel sl) || !(ctx.getPlayer() instanceof ServerPlayer sp)) {
         return InteractionResult.PASS;
      }
      BlockPos pos = ctx.getClickedPos();
      Direction face = ctx.getClickedFace();
      BlockPos spawnPos = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() ? pos : pos.relative(face);

      CourierDroneEntity drone = ModEntities.COURIER_DRONE.get().create(sl);
      if (drone == null) {
         return InteractionResult.FAIL;
      }
      drone.setPos(spawnPos.getX() + 0.5, spawnPos.getY() + 0.35, spawnPos.getZ() + 0.5);
      drone.setYRot(sp.getYRot() + 180.0F);
      drone.ownerUuid = sp.getStringUUID();
      drone.ownerName = sp.getGameProfile().getName();
      drone.homePos = spawnPos;
      sl.addFreshEntity(drone);
      sl.playSound(null, spawnPos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS, 0.65F, 1.35F);

      if (!sp.getAbilities().instabuild) {
         ctx.getItemInHand().shrink(1);
      }
      return InteractionResult.CONSUME;
   }

   @Override
   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
      tips.add(L.c(L.k("ПКМ по блоку — развернуть курьер-дрон")).withStyle(ChatFormatting.GRAY));
      tips.add(L.c(L.k("Доставляет письма и посылки игрокам по воздуху (или в почтовый ящик)")).withStyle(ChatFormatting.DARK_GRAY));
      tips.add(L.c(L.k("Shift+ПКМ по дрону — забрать обратно в инвентарь")).withStyle(ChatFormatting.DARK_GRAY));
   }
}
