package ru.realdocs.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import ru.realdocs.L;
import ru.realdocs.server.DocService;

public class StampItem extends Item {
   public StampItem(Properties props) {
      super(props);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide) {
         ru.realdocs.Side.client(() -> ru.realdocs.client.ui.StampAnim::triggerHand);
      } else if (player instanceof ServerPlayer sp) {
         DocService.applyStamp(sp, hand);
         player.getCooldowns().addCooldown(this, 15);
      }

      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
   }

   @Override
   public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
      consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
         @Override
         public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
            return ru.realdocs.client.held.HeldItemRenderer.get();
         }
      });
   }

   public Component getName(ItemStack stack) {
      return (Component)(stack.hasTag() && stack.getTag().contains("StampOrg")
         ? L.c(L.k("Печать: ") + stack.getTag().getString("StampOrg"))
         : super.getName(stack));
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
      if (stack.hasTag() && stack.getTag().contains("StampId")) {
         tips.add(L.c(L.k("Номер: ") + stack.getTag().getString("StampId")).withStyle(ChatFormatting.GRAY));
      }

      tips.add(L.c(L.k("ПКМ с печатью в основной руке и документом в другой — поставить печать")).withStyle(ChatFormatting.DARK_GRAY));
   }
}
