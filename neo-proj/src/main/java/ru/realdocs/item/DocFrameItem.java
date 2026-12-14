package ru.realdocs.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import ru.realdocs.L;
import ru.realdocs.ModSounds;
import ru.realdocs.entity.DocFrameEntity;

/** Wall Document Frame item: hangs diplomas, licenses, decrees, and passports on office walls. */
public class DocFrameItem extends Item {
   public DocFrameItem(Properties p) {
      super(p);
   }

   @Override
   public InteractionResult useOn(UseOnContext ctx) {
      Direction face = ctx.getClickedFace();
      if (!face.getAxis().isHorizontal()) return InteractionResult.PASS;
      Level level = ctx.getLevel();
      BlockPos wall = ctx.getClickedPos();
      if (!level.getBlockState(wall).isFaceSturdy(level, wall, face)) return InteractionResult.FAIL;
      if (!level.isClientSide) {
         DocFrameEntity e = DocFrameEntity.create(level, wall, face, ItemStack.EMPTY);
         level.addFreshEntity(e);
         level.playSound(null, wall, (SoundEvent)ModSounds.CLICK.get(), SoundSource.BLOCKS, 0.85F, 0.95F);
         if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) {
            ctx.getItemInHand().shrink(1);
         }
      }
      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   @Override
   public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
      tip.add(L.c(L.k("Повесьте на стену и вставьте диплом, лицензию, указ или паспорт.")).withStyle(ChatFormatting.GRAY));
      tip.add(L.c(L.k("Shift+ПКМ по рамке — сменить стиль и размер.")).withStyle(ChatFormatting.DARK_GRAY));
   }
}
