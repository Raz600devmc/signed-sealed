package ru.realdocs.server;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import ru.realdocs.L;
import ru.realdocs.ModItems;
import ru.realdocs.ModSounds;
import ru.realdocs.block.ParcelLockerBlock;
import ru.realdocs.blockentity.ParcelLockerBE;
import ru.realdocs.data.MailCodec;
import ru.realdocs.data.OfficeData;
import ru.realdocs.data.Tags;
import ru.realdocs.entity.CourierDroneEntity;
import ru.realdocs.item.DocumentItem;
import ru.realdocs.item.EnvelopeItem;
import ru.realdocs.item.NewspaperItem;
import ru.realdocs.item.ParcelItem;
import ru.realdocs.item.PassportItem;
import ru.realdocs.model.MailModel;

/** Server-side logic for loading, launching, flying and completing deliveries with Courier Drones (to players & 2x2 Parcel Lockers). */
public final class DroneService {
   private DroneService() {
   }

   public static boolean isDeliverable(ItemStack s) {
      return !s.isEmpty() && (
         s.getItem() instanceof ParcelItem
         || s.getItem() instanceof EnvelopeItem
         || s.getItem() instanceof DocumentItem
         || s.getItem() instanceof NewspaperItem
         || s.getItem() instanceof PassportItem
      );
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
            if (autoTo.startsWith("#")) {
               drone.setTargetName(autoTo);
            } else {
               drone.targetRecipient = autoTo;
               if (drone.getTargetName().isBlank()) {
                  drone.setTargetName(autoTo);
               }
            }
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
      out.putString("Recipient", drone.targetRecipient == null ? "" : drone.targetRecipient);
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

      // All registered Parcel Lockers in this dimension (persisted even across unloaded chunks!)
      ListTag lockerList = new ListTag();
      if (sp.level() instanceof ServerLevel sl) {
         for (OfficeData.LockerRef lr : ParcelLockerService.listLockersIn(sl)) {
            BlockPos lp = BlockPos.of(lr.posLong);
            int dist = (int)Math.round(Math.sqrt(drone.blockPosition().distSqr(lp)));
            CompoundTag lt = new CompoundTag();
            lt.putString("Code", lr.code);
            lt.putInt("Free", lr.freeCells);
            lt.putInt("Dist", dist);
            lt.putString("Owner", lr.ownerName);
            lockerList.add(lt);
         }
      }
      out.put("Lockers", lockerList);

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
               if (autoTo.startsWith("#")) {
                  drone.setTargetName(autoTo);
               } else {
                  drone.targetRecipient = autoTo;
                  if (drone.getTargetName().isBlank() || !drone.getTargetName().startsWith("#")) {
                     drone.setTargetName(autoTo);
                  }
               }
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
            int mode = t.getInt("Mode"); // 0 = player, 1 = parcel locker
            String target = DocService.clean(t.getString("Target"), 32, false);
            String recipient = DocService.clean(t.getString("Recipient"), 32, false);
            if (drone.getCargo().isEmpty()) {
               sp.displayClientMessage(L.c(L.k("Сначала загрузите посылку, письмо или документ в дрон")).withStyle(ChatFormatting.RED), true);
               return;
            }
            if (target.startsWith("#")) {
               mode = 1;
            }
            if (mode == 1) {
               if (target.isBlank()) {
                  sp.displayClientMessage(L.c(L.k("Выберите почтомат из списка")).withStyle(ChatFormatting.RED), true);
                  return;
               }
               BlockPos lockerPos = ParcelLockerService.findLockerPos(sl, target);
               if (lockerPos == null) {
                  sp.displayClientMessage(L.c(L.k("Почтомат не найден в этом мире: ") + target).withStyle(ChatFormatting.RED), true);
                  return;
               }
               String cleanCode = target.startsWith("#") ? target.substring(1).trim() : target.trim();
               drone.setTargetName("#" + cleanCode);
               drone.hasTargetLocker = true;
               drone.targetLockerPos = lockerPos.immutable();
               drone.targetRecipient = recipient.isBlank() ? extractRecipient(drone.getCargo()) : recipient;
               drone.deliveredToLocker = false;
               drone.hoverTicks = 0;
            } else {
               if (target.isBlank()) {
                  sp.displayClientMessage(L.c(L.k("Укажите получателя")).withStyle(ChatFormatting.RED), true);
                  return;
               }
               String[] found = BureauService.findPlayer(sp.server, target);
               if (found == null) {
                  sp.displayClientMessage(L.c(L.k("Игрок не найден: ") + target).withStyle(ChatFormatting.RED), true);
                  return;
               }
               drone.setTargetName(found[1]);
               drone.hasTargetLocker = false;
               drone.targetLockerPos = BlockPos.ZERO;
               drone.targetRecipient = found[1];
               drone.deliveredToLocker = false;
               drone.hoverTicks = 0;
            }
            drone.ownerUuid = sp.getStringUUID();
            drone.ownerName = sp.getGameProfile().getName();
            drone.homePos = drone.blockPosition();
            drone.flightTicks = 0;
            drone.setDroneState(CourierDroneEntity.STATE_LAUNCH);
            sl.playSound(null, drone.blockPosition(), (SoundEvent)ModSounds.DRONE_HUM.get(), SoundSource.NEUTRAL, 0.75F, 1.15F);
            sp.displayClientMessage(
               L.c(L.k(drone.hasTargetLocker ? "Курьер-дрон вылетел к почтомату " : "Курьер-дрон вылетел: ") + drone.getTargetName() + "!").withStyle(ChatFormatting.AQUA),
               true
            );
            break;
         }
      }
   }

   public static void onLaunchFinished(ServerLevel sl, CourierDroneEntity drone) {
      String tgt = drone.getTargetName();
      if (drone.hasTargetLocker || tgt.startsWith("#")) {
         BlockPos lp = drone.hasTargetLocker && !drone.targetLockerPos.equals(BlockPos.ZERO)
            ? drone.targetLockerPos
            : ParcelLockerService.findLockerPos(sl, tgt);
         ParcelLockerBE locker = lp != null && sl.getBlockEntity(lp) instanceof ParcelLockerBE be
            ? be
            : ParcelLockerService.findByCode(sl, tgt);
         if (locker != null) {
            BlockPos pos = locker.getBlockPos();
            drone.hasTargetLocker = true;
            drone.targetLockerPos = pos.immutable();
            // Position drone on final approach 4 blocks in front and 6 blocks above the 2x2 Parcel Locker!
            BlockState st = sl.getBlockState(pos);
            Direction f = st.hasProperty(ParcelLockerBlock.FACING) ? st.getValue(ParcelLockerBlock.FACING) : Direction.NORTH;
            Vec3 hover = CourierDroneEntity.lockerHoverPoint(sl, pos);
            drone.setPos(hover.x + f.getStepX() * 3.5, hover.y + 6.0, hover.z + f.getStepZ() * 3.5);
            drone.flightTicks = 0;
            drone.hoverTicks = 0;
            drone.deliveredToLocker = false;
            drone.setDroneState(CourierDroneEntity.STATE_DELIVER);
            sl.playSound(null, pos, (SoundEvent)ModSounds.DRONE_HUM.get(), SoundSource.BLOCKS, 0.7F, 1.12F);
         } else {
            ServerPlayer sender = BureauService.online(sl.getServer(), drone.ownerUuid);
            if (sender != null) {
               sender.sendSystemMessage(L.c("✈ " + L.k("Почтомат не найден — груз возвращён: ") + tgt).withStyle(ChatFormatting.RED));
            }
            finishReturn(sl, drone);
         }
         return;
      }
      ServerPlayer target = sl.getServer().getPlayerList().getPlayerByName(tgt);
      if (target != null && target.level() == sl) {
         drone.setPos(target.getX(), target.getY() + 9.0, target.getZ());
         drone.flightTicks = 0;
         drone.setDroneState(CourierDroneEntity.STATE_DELIVER);
         sl.playSound(null, target.blockPosition(), (SoundEvent)ModSounds.DRONE_HUM.get(), SoundSource.PLAYERS, 0.65F, 1.1F);
         target.displayClientMessage(L.c(L.k("✈ К вам подлетает курьер-дрон от ") + drone.ownerName + "!").withStyle(ChatFormatting.AQUA), true);
      } else {
         deliverOfflineFallback(sl, drone);
      }
   }

   /** Called while the 3D Courier Drone hovers directly in front of the 2x2 Parcel Locker! */
   public static void completeLockerDelivery(ServerLevel sl, CourierDroneEntity drone) {
      ItemStack cargo = drone.getCargo();
      if (cargo.isEmpty()) return;
      BlockPos lp = drone.targetLockerPos;
      ParcelLockerBE locker = !lp.equals(BlockPos.ZERO) && sl.getBlockEntity(lp) instanceof ParcelLockerBE be
         ? be
         : ParcelLockerService.findByCode(sl, drone.getTargetName());
      if (locker == null) {
         ServerPlayer sender = BureauService.online(sl.getServer(), drone.ownerUuid);
         if (sender != null) {
            sender.sendSystemMessage(L.c("✈ " + L.k("Почтомат был удалён — дрон возвращает груз.")).withStyle(ChatFormatting.RED));
         }
         return;
      }
      String rec = drone.targetRecipient != null && !drone.targetRecipient.isBlank()
         ? drone.targetRecipient
         : extractRecipient(cargo);
      boolean isParcel = cargo.getItem() instanceof ParcelItem;
      if (ParcelLockerService.deliverFromDrone(sl, locker, cargo, rec, drone.ownerUuid, drone.ownerName)) {
         drone.setCargo(ItemStack.EMPTY);
         sl.playSound(null, locker.getBlockPos(), (SoundEvent)ModSounds.READER_OK.get(), SoundSource.BLOCKS, 0.8F, 1.15F);
         Vec3 mid = CourierDroneEntity.lockerFaceTarget(sl, locker.getBlockPos()).lerp(drone.position(), 0.45);
         sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, mid.x, mid.y, mid.z, 12, 0.35, 0.3, 0.35, 0.02);
         sl.sendParticles(ParticleTypes.END_ROD, mid.x, mid.y, mid.z, 6, 0.2, 0.2, 0.2, 0.03);
         ServerPlayer sender = BureauService.online(sl.getServer(), drone.ownerUuid);
         if (sender != null) {
            AdvService.onMailSent(sender, 1);
            if (isParcel) AdvService.onParcelSent(sender);
         }
      } else {
         sl.playSound(null, locker.getBlockPos(), (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
         ServerPlayer sender = BureauService.online(sl.getServer(), drone.ownerUuid);
         if (sender != null) {
            sender.sendSystemMessage(L.c("✈ " + L.k("Все 12 ячеек почтомата заняты — дрон возвращает груз: ") + drone.getTargetName()).withStyle(ChatFormatting.RED));
         }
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
