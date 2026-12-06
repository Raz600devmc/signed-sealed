package ru.realdocs.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import ru.realdocs.L;
import ru.realdocs.data.Tags;
import ru.realdocs.model.PostageStampModel;
import ru.realdocs.server.PostageStampService;

/**
 * Collectible & custom-drawn Postage Stamp item.
 * - RMB opens the Postage Stamp Designer & Real-World Catalog.
 * - RMB while holding an Envelope or Parcel in offhand sticks the stamp directly onto it!
 */
public class PostageStampItem extends Item {
   public static final String TAG = "PostageStamp";

   public PostageStampItem(Properties props) {
      super(props);
   }

   @Override
   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.isClientSide && player instanceof ServerPlayer sp) {
         PostageStampService.useItem(sp, hand);
      }
      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
   }

   @Override
   public Component getName(ItemStack stack) {
      CompoundTag t = Tags.element(stack, TAG);
      if (t == null || t.getString("Name").isBlank()) {
         return super.getName(stack);
      }
      String val = t.getString("Value");
      return L.c(L.k("Марка «") + L.k(t.getString("Name")) + "»" + (val.isBlank() ? "" : " (" + val + ")"));
   }

   @Override
   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
      CompoundTag t = Tags.element(stack, TAG);
      if (t == null || t.getString("Name").isBlank()) {
         tips.add(L.c(L.k("ПКМ — выбрать реальную марку или нарисовать свою")).withStyle(ChatFormatting.GRAY));
         tips.add(L.c(L.k("Держите конверт или посылку во второй руке, чтобы наклеить")).withStyle(ChatFormatting.DARK_GRAY));
         return;
      }
      PostageStampModel m = PostageStampModel.fromTag(t);
      if (!m.country.isBlank()) {
         tips.add(L.c(L.k(m.country) + (m.year.isBlank() ? "" : " · " + m.year)).withStyle(ChatFormatting.GOLD));
      }
      if (!m.value.isBlank()) {
         tips.add(L.c(L.k("Номинал: ") + m.value).withStyle(ChatFormatting.GRAY));
      }
      if (!m.author.isBlank()) {
         tips.add(L.c(L.k("Автор: ") + m.author).withStyle(ChatFormatting.DARK_GRAY));
      }
      tips.add(L.c(L.k("ПКМ с конвертом/посылкой во 2-й руке — наклеить марку")).withStyle(ChatFormatting.DARK_AQUA));
   }
}
