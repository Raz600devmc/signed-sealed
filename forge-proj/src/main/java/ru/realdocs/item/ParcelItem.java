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
import ru.realdocs.server.ParcelService;

/**
 * Cardboard mail parcel for sending arbitrary items via mailboxes with wax-seal tamper protection.
 */
public class ParcelItem extends Item {
   public static final String TAG = "RealParcel";
   public static final int OPEN = 0;
   public static final int SEALED = 1;
   public static final int BROKEN = 2;

   public ParcelItem(Properties props) {
      super(props);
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

   @Override
   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.isClientSide && player instanceof ServerPlayer sp) {
         ParcelService.open(sp, hand);
      }
      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
   }

   @Override
   public Component getName(ItemStack stack) {
      CompoundTag t = Tags.element(stack, TAG);
      if (t == null) {
         return super.getName(stack);
      }
      int st = t.getInt("State");
      String to = t.getString("To");
      String base = st == SEALED ? L.k("Запечатанная посылка") : (st == BROKEN ? L.k("Вскрытая посылка") : L.k("Посылка"));
      return L.c(base + (to.isEmpty() ? "" : L.k(" для ") + to));
   }

   @Override
   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
      CompoundTag t = Tags.element(stack, TAG);
      if (t == null) {
         tips.add(L.c(L.k("ПКМ — упаковать предметы, указать получателя и запечатать")).withStyle(ChatFormatting.GRAY));
         tips.add(L.c(L.k("Отправка — через любой почтовый ящик")).withStyle(ChatFormatting.DARK_GRAY));
         return;
      }
      String from = t.getString("From");
      String note = t.getString("Note");
      int st = t.getInt("State");
      int slots = t.getList("Items", 10).size();
      int weight = t.getInt("Weight");

      if (!from.isEmpty()) {
         tips.add(L.c(L.k("От: ") + from).withStyle(ChatFormatting.GRAY));
      }
      if (!note.isEmpty()) {
         tips.add(L.c("«" + note + "»").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
      }
      tips.add(L.c(L.k("Вложений: ") + slots + "/" + ParcelService.MAX_SLOTS + " · " + L.k("Вес: ") + weight + "/" + ParcelService.MAX_WEIGHT).withStyle(ChatFormatting.GRAY));

      if (st == SEALED) {
         int codCnt = t.getInt("CodCnt");
         if (codCnt > 0) {
            tips.add(L.c("💰 " + L.k("Наложенный платёж (COD): ") + ru.realdocs.server.FeeUtil.format(t.getString("CodItem"), codCnt)).withStyle(ChatFormatting.GOLD));
         }
         tips.add(L.c(L.k("Сургучная пломба цела (запечатал: ") + t.getString("Sealer") + ", " + t.getString("SealDate") + ")").withStyle(ChatFormatting.DARK_RED));
         tips.add(L.c(L.k("ПКМ — проверить пломбу и распаковать")).withStyle(ChatFormatting.DARK_GRAY));
      } else if (st == BROKEN) {
         tips.add(L.c(L.k("Пломба сломана! Вскрыл: ") + t.getString("BrokenBy") + " (" + t.getString("BrokenDate") + ")").withStyle(ChatFormatting.GOLD));
      } else {
         tips.add(L.c(L.k("Не запечатана — можно добавлять предметы")).withStyle(ChatFormatting.DARK_GRAY));
      }
      java.util.List<ru.realdocs.model.PostageStampModel.Placed> psList = ru.realdocs.model.PostageStampModel.readPlacedList(
         t, "PStamps", Tags.element(stack, "PostageStamp")
      );
      if (!psList.isEmpty()) {
         StringBuilder sb = new StringBuilder();
         for (int i = 0; i < psList.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(L.k(psList.get(i).stamp.name));
         }
         tips.add(L.c("✉ " + L.k("Марки: ") + sb).withStyle(ChatFormatting.AQUA));
      }
   }
}
