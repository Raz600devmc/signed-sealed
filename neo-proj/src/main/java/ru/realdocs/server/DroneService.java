package ru.realdocs.server;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import ru.realdocs.L;
import ru.realdocs.ModItems;
import ru.realdocs.data.MailCodec;
import ru.realdocs.data.OfficeData;
import ru.realdocs.data.Tags;
import ru.realdocs.entity.CourierDroneEntity;
import ru.realdocs.item.EnvelopeItem;
import ru.realdocs.item.ParcelItem;
import ru.realdocs.model.MailModel;

/** Server-side logic for loading, launching, flying and completing deliveries with Courier Drones. */
public final class DroneService {
   private DroneService() {
   }

   public static boolean isDeliverable(ItemStack s) {
      return !s.isEmpty() && (s.getItem() instanceof EnvelopeItem || s.getItem() instanceof ParcelItem);
   }

   private static String extractRecipient(ItemStack cargo) {
      if (cargo.getItem() instanceof ParcelItem) {
         CompoundTag t = Tags.element(cargo, ParcelItem.TAG);
         return t == null ? "" : t.getString("To");
      }
      if (cargo.getItem() instanceof EnvelopeItem) {
         MailModel m = MailCodec.readMail(cargo);
         return m.to == null ? "" : m.to;
      }
      return "";
   }

   public static void interact(ServerPlayer sp, CourierDroneEntity drone) {
      if (!drone.ownerUuid.isEmpty() && !drone.ownerUuid.equals(sp.getStringUUID()) && !sp.hasPermissions(2)) {
         sp.displayClientMessage(L.c(L.k("Этот дрон принадлежит: ") + drone.ownerName).withStyle(ChatFormatting.RED), true);
         return;
      }
      // Quick-load deliverable item from main hand if drone is currently empty
      ItemStack held = sp.getMainHandItem();
      if (drone.getCargo().isEmpty() && isDeliverable(held)) {
         ItemStack one = held.copy();
         one.setCount(1);
         drone.setCargo(one);
         if (!sp.getAbilities().instabuild) {
            held.shrink(1);
         }
         String autoTo = extractRecipient(one);
         if (!autoTo.isBlank()) {
            drone.setTargetName(autoTo);
         }
         sp.level().playSound(null, drone.blockPosition(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.PLAYERS, 0.8F, 1.2F);
      }
      sendGui(sp, drone);
   }

   public static void sendGui(ServerPlayer sp, CourierDroneEntity drone) {
      BureauService.sendNames(sp);
      CompoundTag out = new CompoundTag();
      out.putInt("EntityId", drone.getId());
      out.putString("Target", drone.getTargetName());
      ItemStack cargo = drone.getCargo();
      out.putBoolean("HasCargo", !cargo.isEmpty());
      out.putString("CargoName", cargo.isEmpty() ? "" : L.s(cargo.getHoverName()));
      boolean targetOnline = !drone.getTargetName().isBlank() && sp.server.getPlayerList().getPlayerByName(drone.getTargetName()) != null;
      out.putBoolean("Online", targetOnline);

      ListTag invList = new ListTag();
      Inventory inv = sp.getInventory();
      for (int i = 0; i < 36; i++) {
         ItemStack s = inv.getItem(i);
         if (isDeliverable(s)) {
            CompoundTag e = new CompoundTag();
            e.putInt("Slot", i);
            e.putString("Name", L.s(s.getHoverName()));
            e.putString("To", extractRecipient(s));
            invList.add(e);
         }
      }
      out.put("Inv", invList);
      BureauService.send(sp, "drone", out);
   }

   public static void handle(ServerPlayer sp, String action, CompoundTag t) {
      if (!(sp.level() instanceof ServerLevel sl)) {
         return;
      }
      Entity ent = sl.getEntity(t.getInt("EntityId"));
      if (!(ent instanceof CourierDroneEntity drone) || drone.getDroneState() != CourierDroneEntity.STATE_IDLE || drone.distanceToSqr(sp) > 100.0) {
         return;
      }
      if (!drone.ownerUuid.isEmpty() && !drone.ownerUuid.equals(sp.getStringUUID()) && !sp.hasPermissions(2)) {
         return;
      }
      switch (action) {
         case "drone_load": {
            int slot = t.getInt("Slot");
            if (slot < 0 || slot >= 36) return;
            ItemStack src = sp.getInventory().getItem(slot);
            if (!isDeliverable(src)) return;
            // Return existing cargo first if any
            if (!drone.getCargo().isEmpty()) {
               ItemStack old = drone.getCargo();
               if (!sp.getInventory().add(old.copy())) sp.drop(old.copy(), false);
            }
            ItemStack one = src.copy();
            one.setCount(1);
            drone.setCargo(one);
            if (!sp.getAbilities().instabuild) {
               src.shrink(1);
            }
            String autoTo = extractRecipient(one);
            if (!autoTo.isBlank()) {
               drone.setTargetName(autoTo);
            }
            sendGui(sp, drone);
            break;
         }
         case "drone_unload": {
            if (!drone.getCargo().isEmpty()) {
               ItemStack old = drone.getCargo();
               if (!sp.getInventory().add(old.copy())) sp.drop(old.copy(), false);
               drone.setCargo(ItemStack.EMPTY);
            }
            sendGui(sp, drone);
            break;
         }
         case "drone_pickup": {
            drone.pickupBy(sp);
            break;
         }
         case "drone_launch": {
            String target = DocService.clean(t.getString("Target"), 32, false);
            if (drone.getCargo().isEmpty()) {
               sp.displayClientMessage(L.c(L.k("Сначала загрузите письмо или посылку в дрон")).withStyle(ChatFormatting.RED), true);
               return;
            }
            if (target.isBlank()) {
               sp.displayClientMessage(L.c(L.k("Укажите получателя")).withStyle(ChatFormatting.RED), true);
               return;
            }
            if (target.startsWith("#")) {
               if (ParcelLockerService.findByCode(sl, target) == null) {
                  sp.displayClientMessage(L.c(L.k("Почтомат не найден (или чанк выгружен): ") + target).withStyle(ChatFormatting.RED), true);
                  return;
               }
               drone.setTargetName(target);
            } else {
               String[] found = BureauService.findPlayer(sp.server, target);
               if (found == null) {
                  sp.displayClientMessage(L.c(L.k("Игрок не найден: ") + target).withStyle(ChatFormatting.RED), true);
                  return;
               }
               drone.setTargetName(found[1]);
            }
            drone.ownerUuid = sp.getStringUUID();
            drone.ownerName = sp.getGameProfile().getName();
            drone.homePos = drone.blockPosition();
            drone.flightTicks = 0;
            drone.setDroneState(CourierDroneEntity.STATE_LAUNCH);
            sl.playSound(null, drone.blockPosition(), (net.minecraft.sounds.SoundEvent)ru.realdocs.ModSounds.DRONE_HUM.get(), SoundSource.NEUTRAL, 0.75F, 1.15F);
            sp.displayClientMessage(L.c(L.k("Курьер-дрон вылетел: ") + drone.getTargetName() + "!").withStyle(ChatFormatting.AQUA), true);
            break;
         }
      }
   }

   public static void onLaunchFinished(ServerLevel sl, CourierDroneEntity drone) {
      String tgt = drone.getTargetName();
      if (tgt.startsWith("#")) {
         ru.realdocs.blockentity.ParcelLockerBE locker = ParcelLockerService.findByCode(sl, tgt);
         if (locker != null && !drone.getCargo().isEmpty()) {
            String rec = extractRecipient(drone.getCargo());
            if (ParcelLockerService.deliverFromDrone(sl, locker, drone.getCargo(), rec, drone.ownerUuid, drone.ownerName)) {
               drone.setCargo(ItemStack.EMPTY);
            } else {
               ServerPlayer sender = BureauService.online(sl.getServer(), drone.ownerUuid);
               if (sender != null) {
                  sender.sendSystemMessage(L.c("✈ " + L.k("Все ячейки почтомата заняты: ") + tgt).withStyle(ChatFormatting.RED));
               }
            }
         }
         finishReturn(sl, drone);
         return;
      }
      ServerPlayer target = sl.getServer().getPlayerList().getPlayerByName(tgt);
      if (target != null && target.level() == sl) {
         // Arrive cleanly 9 blocks above recipient
         drone.setPos(target.getX(), target.getY() + 9.0, target.getZ());
         drone.flightTicks = 0;
         drone.setDroneState(CourierDroneEntity.STATE_DELIVER);
         sl.playSound(null, target.blockPosition(), (net.minecraft.sounds.SoundEvent)ru.realdocs.ModSounds.DRONE_HUM.get(), SoundSource.PLAYERS, 0.65F, 1.1F);
         target.displayClientMessage(L.c(L.k("✈ К вам подлетает курьер-дрон от ") + drone.ownerName + "!").withStyle(ChatFormatting.AQUA), true);
      } else {
         deliverOfflineFallback(sl, drone);
      }
   }

   public static void completeDelivery(ServerLevel sl, CourierDroneEntity drone, ServerPlayer target) {
      ItemStack cargo = drone.getCargo();
      if (!cargo.isEmpty()) {
         boolean isParcel = cargo.getItem() instanceof ParcelItem;
         if (!target.getInventory().add(cargo.copy())) {
            target.drop(cargo.copy(), false);
         }
         drone.setCargo(ItemStack.EMPTY);
         sl.playSound(null, target.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.55F, 1.45F);
         target.sendSystemMessage(
            L.c("✈ " + L.k("Курьер-дрон доставил вам ") + L.s(cargo.getHoverName()) + L.k(" от ") + drone.ownerName + ".").withStyle(ChatFormatting.GREEN)
         );
         ServerPlayer sender = BureauService.online(sl.getServer(), drone.ownerUuid);
         if (sender != null) {
            sender.sendSystemMessage(
               L.c("✈ " + L.k("Дрон успешно доставил груз игроку ") + target.getGameProfile().getName() + "!").withStyle(ChatFormatting.GREEN)
            );
            AdvService.onMailSent(sender, 1);
            if (isParcel) AdvService.onParcelSent(sender);
         }
      }
      drone.flightTicks = 0;
      drone.setDroneState(CourierDroneEntity.STATE_RETURN);
   }

   private static boolean deliverToMailbox(ServerLevel sl, String uuid, ItemStack stack, String from, boolean checkLimit) {
      ru.realdocs.data.DocStore store = ru.realdocs.data.DocStore.get(sl.getServer());
      java.util.List<CompoundTag> box = MailService.box(store, uuid);
      if (checkLimit && box.size() >= MailService.MAX_BOX) {
         return false;
      }
      CompoundTag entry = new CompoundTag();
      entry.put("Item", ru.realdocs.Plat.saveStack(stack, sl));
      entry.putString("From", from == null ? "" : from);
      entry.putLong("Time", System.currentTimeMillis());
      box.add(entry);
      store.setDirty();
      return true;
   }

   public static void deliverOfflineFallback(ServerLevel sl, CourierDroneEntity drone) {
      ItemStack cargo = drone.getCargo();
      OfficeData od = OfficeData.get(sl.getServer());
      String[] found = BureauService.findPlayer(sl.getServer(), drone.getTargetName());
      String targetUuid = found != null ? found[0] : od.uuidOf(drone.getTargetName());
      String targetName = found != null ? found[1] : drone.getTargetName();
      if (!cargo.isEmpty() && targetUuid != null) {
         boolean isParcel = cargo.getItem() instanceof ParcelItem;
         if (deliverToMailbox(sl, targetUuid, cargo.copy(), drone.ownerName, true)) {
            ServerPlayer otherDim = BureauService.online(sl.getServer(), targetUuid);
            if (otherDim != null) {
               MailService.notifyNew(otherDim, drone.ownerName);
            } else {
               od.notice(targetUuid, "✈ " + L.k("Курьер-дрон доставил в ваш почтовый ящик: ") + L.s(cargo.getHoverName()) + " (" + drone.ownerName + ")");
            }
            drone.setCargo(ItemStack.EMPTY);
            ServerPlayer sender = BureauService.online(sl.getServer(), drone.ownerUuid);
            if (sender != null) {
               sender.sendSystemMessage(
                  L.c("✈ " + L.k("Получатель в другом мире или оффлайн — дрон доставил груз в почтовый ящик ") + targetName + ".").withStyle(ChatFormatting.YELLOW)
               );
               AdvService.onMailSent(sender, 1);
               if (isParcel) AdvService.onParcelSent(sender);
            }
         } else {
            ServerPlayer sender = BureauService.online(sl.getServer(), drone.ownerUuid);
            if (sender != null) {
               sender.sendSystemMessage(
                  L.c("✈ " + L.k("Почтовый ящик получателя переполнен: ") + targetName + ".").withStyle(ChatFormatting.RED)
               );
            }
         }
      }
      finishReturn(sl, drone);
   }

   public static void finishReturn(ServerLevel sl, CourierDroneEntity drone) {
      ItemStack droneItem = new ItemStack(ModItems.COURIER_DRONE.get());
      ItemStack leftover = drone.getCargo();
      ServerPlayer sender = BureauService.online(sl.getServer(), drone.ownerUuid);
      if (sender != null) {
         if (!leftover.isEmpty()) {
            if (!sender.getInventory().add(leftover.copy())) {
               sender.drop(leftover.copy(), false);
            }
            drone.setCargo(ItemStack.EMPTY);
         }
         if (!sender.getInventory().add(droneItem)) {
            sender.drop(droneItem, false);
         }
         sender.displayClientMessage(L.c(L.k("Курьер-дрон вернулся в ваш инвентарь")).withStyle(ChatFormatting.GRAY), true);
      } else if (!drone.ownerUuid.isEmpty()) {
         if (!leftover.isEmpty()) {
            deliverToMailbox(sl, drone.ownerUuid, leftover.copy(), drone.ownerName, false);
            drone.setCargo(ItemStack.EMPTY);
         }
         deliverToMailbox(sl, drone.ownerUuid, droneItem, drone.ownerName, false);
      } else {
         drone.dropSafely(sl, drone.homePos);
      }
      drone.discard();
   }
}
