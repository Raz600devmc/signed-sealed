package ru.realdocs.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import ru.realdocs.L;
import ru.realdocs.ModEntities;
import ru.realdocs.entity.BorderGuardEntity;

/** Badge item that posts a customizable Border Guard NPC at a checkpoint. */
public class BorderGuardItem extends Item {
   public BorderGuardItem(Properties props) {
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
      BlockPos clicked = ctx.getClickedPos();
      Direction face = ctx.getClickedFace();
      BlockPos spawnPos = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty() ? clicked : clicked.relative(face);

      BorderGuardEntity guard = ModEntities.BORDER_GUARD.get().create(sl);
      if (guard == null) {
         return InteractionResult.FAIL;
      }
      float yaw = (sp.getYRot() + 180.0F) % 360.0F;
      guard.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, yaw, 0.0F);
      guard.setHomeYaw(yaw);
      guard.ownerUuid = sp.getUUID().toString();
      guard.ownerName = sp.getGameProfile().getName();
      guard.applyGuardName(L.t("Пограничник"));
      sl.addFreshEntity(guard);

      if (!sp.getAbilities().instabuild) {
         ctx.getItemInHand().shrink(1);
      }
      sp.displayClientMessage(L.c(L.k("Пограничник выставлен на пост. Shift + ПКМ пустой рукой — настройка.")).withStyle(ChatFormatting.GREEN), true);
      ru.realdocs.server.AdvService.onGuardPlaced(sp);
      return InteractionResult.CONSUME;
   }

   @Override
   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
      tips.add(L.c(L.k("ПКМ по блоку — выставить пограничника на пост")).withStyle(ChatFormatting.GRAY));
      tips.add(L.c(L.k("Shift + ПКМ по НПС — полная настройка проверок, фраз и тревоги")).withStyle(ChatFormatting.DARK_GRAY));
   }
}
