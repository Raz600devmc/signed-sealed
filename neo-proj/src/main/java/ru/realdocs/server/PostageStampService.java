package ru.realdocs.server;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ru.realdocs.L;
import ru.realdocs.ModItems;
import ru.realdocs.data.MailCodec;
import ru.realdocs.data.OfficeData;
import ru.realdocs.data.Tags;
import ru.realdocs.item.EnvelopeItem;
import ru.realdocs.item.ParcelItem;
import ru.realdocs.item.PostageStampItem;
import ru.realdocs.model.PostageStampModel;

/** Server-side service for player-designed postage stamps, real-world stamp catalog, and placing stamps anywhere on envelopes & parcels. */
public final class PostageStampService {
   public static final int MAX_STAMPS = 6;

   private PostageStampService() {
   }

   public static void useItem(ServerPlayer sp, InteractionHand hand) {
      ItemStack stampStack = sp.getItemInHand(hand);
      if (!(stampStack.getItem() instanceof PostageStampItem)) {
         return;
      }
      InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
      ItemStack other = sp.getItemInHand(otherHand);
      CompoundTag stTag = Tags.element(stampStack, PostageStampItem.TAG);

      // Quick-stick onto offhand envelope or parcel if stamp is already printed
      if (stTag != null && !stTag.getString("Name").isBlank()
            && (other.getItem() instanceof EnvelopeItem || other.getItem() instanceof ParcelItem)) {
         if (affixAuto(sp, other, PostageStampModel.fromTag(stTag))) {
            if (!sp.getAbilities().instabuild) {
               stampStack.shrink(1);
            }
         }
         return;
      }

      openEditor(sp, hand == InteractionHand.OFF_HAND, stTag);
   }

   public static void openEditor(ServerPlayer sp, boolean offhand, CompoundTag currentStamp) {
      OfficeData od = OfficeData.get(sp.server);
      CompoundTag out = new CompoundTag();
      out.putBoolean("Offhand", offhand);
      out.putBoolean("FromItem", sp.getItemInHand(offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND).getItem() instanceof PostageStampItem);
      if (currentStamp != null) {
         out.put("Current", currentStamp.copy());
      }
      ListTag custom = new ListTag();
      for (CompoundTag c : od.postageStamps.values()) {
         custom.add(c.copy());
      }
      out.put("Custom", custom);
      BureauService.send(sp, "pstamp_editor", out);
   }

   private static boolean affixAuto(ServerPlayer sp, ItemStack target, PostageStampModel stamp) {
      String containerTag = target.getItem() instanceof EnvelopeItem ? MailCodec.MAIL_TAG : ParcelItem.TAG;
      CompoundTag c = Tags.element(target, containerTag);
      List<PostageStampModel.Placed> list = PostageStampModel.readPlacedList(c, "PStamps", Tags.element(target, "PostageStamp"));
      if (list.size() >= MAX_STAMPS) {
         sp.displayClientMessage(L.c(L.k("Максимум 6 марок на одном отправлении")).withStyle(ChatFormatting.YELLOW), true);
         return false;
      }
      // Stagger nicely in upper-right corner if sticking quickly via offhand
      float x = Math.max(0.14F, 0.88F - (list.size() % 3) * 0.15F);
      float y = 0.21F + (list.size() / 3) * 0.30F;
      return placeStampOn(sp, target, containerTag, stamp, x, y);
   }

   private static boolean placeStampOn(ServerPlayer sp, ItemStack target, String containerTag, PostageStampModel stamp, float x, float y) {
      CompoundTag c = Tags.element(target, containerTag);
      List<PostageStampModel.Placed> list = PostageStampModel.readPlacedList(c, "PStamps", Tags.element(target, "PostageStamp"));
      if (list.size() >= MAX_STAMPS) {
         sp.displayClientMessage(L.c(L.k("Максимум 6 марок на одном отправлении")).withStyle(ChatFormatting.YELLOW), true);
         return false;
      }
      float rot = ((list.size() * 7 + stamp.name.hashCode()) % 7) - 3.0F;
      list.add(new PostageStampModel.Placed(stamp, x, y, rot));
      Tags.update(target, root -> {
         CompoundTag box = root.contains(containerTag, 10) ? root.getCompound(containerTag) : new CompoundTag();
         box.put("PStamps", PostageStampModel.writePlacedList(list));
         root.put(containerTag, box);
         root.put("PostageStamp", stamp.toTag());
      });
      sp.level().playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.85F, 1.35F);
      sp.displayClientMessage(
         L.c(L.k("Наклеена марка «") + L.k(stamp.name) + "»" + (stamp.value.isBlank() ? "" : " (" + stamp.value + ")")).withStyle(ChatFormatting.GREEN),
         true
      );
      return true;
   }

   private static ItemStack takeStampFromInv(ServerPlayer sp, int preferredSlot) {
      if (preferredSlot >= 0 && preferredSlot < sp.getInventory().getContainerSize()) {
         ItemStack s = sp.getInventory().getItem(preferredSlot);
         if (s.getItem() instanceof PostageStampItem) {
            CompoundTag st = Tags.element(s, PostageStampItem.TAG);
            if (st != null && !st.getString("Name").isBlank()) {
               return s;
            }
         }
      }
      for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
         ItemStack s = sp.getInventory().getItem(i);
         if (s.getItem() instanceof PostageStampItem) {
            CompoundTag st = Tags.element(s, PostageStampItem.TAG);
            if (st != null && !st.getString("Name").isBlank()) {
               return s;
            }
         }
      }
      return ItemStack.EMPTY;
   }

   public static void handle(ServerPlayer sp, String action, CompoundTag t) {
      switch (action) {
         case "pstamp_open": {
            openEditor(sp, false, null);
            break;
         }
         case "pstamp_save_catalog": {
            PostageStampModel m = sanitize(sp, PostageStampModel.fromTag(t.getCompound("Stamp")));
            if (m.name.isBlank()) {
               sp.displayClientMessage(L.c(L.k("Укажите название марки")).withStyle(ChatFormatting.RED), true);
               return;
            }
            OfficeData od = OfficeData.get(sp.server);
            if (od.postageStamps.size() >= 64 && !od.postageStamps.containsKey(m.id)) {
               sp.displayClientMessage(L.c(L.k("Каталог марок переполнен (макс. 64)")).withStyle(ChatFormatting.RED), true);
               return;
            }
            m.id = "custom_" + (++od.stampCounter);
            od.postageStamps.put(m.id, m.toTag());
            od.setDirty();
            sp.displayClientMessage(L.c(L.k("Марка «") + L.k(m.name) + L.k("» сохранена в общий каталог!")).withStyle(ChatFormatting.GREEN), true);
            openEditor(sp, t.getBoolean("Offhand"), m.toTag());
            break;
         }
         case "pstamp_print": {
            PostageStampModel m = sanitize(sp, PostageStampModel.fromTag(t.getCompound("Stamp")));
            if (m.name.isBlank()) {
               m.name = "Почтовая марка";
            }
            InteractionHand hand = t.getBoolean("Offhand") ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack held = sp.getItemInHand(hand);
            if (held.getItem() instanceof PostageStampItem) {
               ItemStack one = held.getCount() <= 1 ? held : held.split(1);
               Tags.update(one, root -> root.put(PostageStampItem.TAG, m.toTag()));
               if (one != held) {
                  PaperService.give(sp, one);
               }
            } else {
               if (!sp.getAbilities().instabuild) {
                  int paperSlot = -1;
                  for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                     if (sp.getInventory().getItem(i).is(Items.PAPER)) {
                        paperSlot = i;
                        break;
                     }
                  }
                  if (paperSlot < 0) {
                     sp.displayClientMessage(L.c(L.k("Нужен 1 лист бумаги для печати марки")).withStyle(ChatFormatting.RED), true);
                     return;
                  }
                  sp.getInventory().getItem(paperSlot).shrink(1);
               }
               ItemStack fresh = new ItemStack(ModItems.POSTAGE_STAMP.get());
               Tags.update(fresh, root -> root.put(PostageStampItem.TAG, m.toTag()));
               PaperService.give(sp, fresh);
            }
            sp.level().playSound(null, sp.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.85F, 1.25F);
            sp.displayClientMessage(L.c(L.k("Напечатана марка «") + L.k(m.name) + "»!").withStyle(ChatFormatting.GREEN), true);
            break;
         }
         case "pstamp_place_envelope": {
            InteractionHand hand = t.getBoolean("Offhand") ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack env = sp.getItemInHand(hand);
            if (!(env.getItem() instanceof EnvelopeItem)) {
               return;
            }
            ItemStack src = takeStampFromInv(sp, t.getInt("Slot"));
            if (src.isEmpty()) {
               sp.displayClientMessage(L.c(L.k("В инвентаре нет готовой почтовой марки")).withStyle(ChatFormatting.YELLOW), true);
               return;
            }
            PostageStampModel m = PostageStampModel.fromTag(Tags.element(src, PostageStampItem.TAG));
            ItemStack singleEnv = env.getCount() <= 1 ? env : env.split(1);
            float x = clampCoord(t.contains("X") ? t.getFloat("X") : 0.86F, 0.86F);
            float y = clampCoord(t.contains("Y") ? t.getFloat("Y") : 0.21F, 0.21F);
            if (placeStampOn(sp, singleEnv, MailCodec.MAIL_TAG, m, x, y)) {
               if (!sp.getAbilities().instabuild) {
                  src.shrink(1);
               }
               if (singleEnv != env) {
                  PaperService.give(sp, singleEnv);
               }
            }
            break;
         }
         case "pstamp_place_parcel":
         case "pstamp_affix_parcel": {
            InteractionHand hand = t.getBoolean("Offhand") ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack parcel = sp.getItemInHand(hand);
            if (!(parcel.getItem() instanceof ParcelItem)) {
               return;
            }
            ItemStack src = takeStampFromInv(sp, t.contains("Slot") ? t.getInt("Slot") : -1);
            if (src.isEmpty()) {
               sp.displayClientMessage(L.c(L.k("В инвентаре нет готовой почтовой марки")).withStyle(ChatFormatting.YELLOW), true);
               return;
            }
            PostageStampModel m = PostageStampModel.fromTag(Tags.element(src, PostageStampItem.TAG));
            boolean placed;
            if (t.contains("X") && t.contains("Y")) {
               placed = placeStampOn(sp, parcel, ParcelItem.TAG, m, clampCoord(t.getFloat("X"), 0.82F), clampCoord(t.getFloat("Y"), 0.20F));
            } else {
               placed = affixAuto(sp, parcel, m);
            }
            if (placed) {
               if (!sp.getAbilities().instabuild) {
                  src.shrink(1);
               }
               ParcelService.open(sp, hand);
            }
            break;
         }
      }
   }

   private static float clampCoord(float v, float fallback) {
      if (!Float.isFinite(v)) {
         return fallback;
      }
      return Math.max(0.05F, Math.min(0.95F, v));
   }

   private static PostageStampModel sanitize(ServerPlayer sp, PostageStampModel m) {
      m.name = DocService.clean(m.name, 28, false);
      m.country = DocService.clean(m.country, 24, false);
      m.value = DocService.clean(m.value, 10, false);
      m.year = DocService.clean(m.year, 8, false);
      if (m.author.isBlank()) {
         m.author = sp.getGameProfile().getName();
      }
      return m;
   }
}
