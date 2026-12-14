package ru.realdocs.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import ru.realdocs.ModItems;
import ru.realdocs.block.ParcelLockerBlock;
import ru.realdocs.server.DroneService;

/**
 * Autonomous 3D postal Courier Drone:
 * carries an Envelope, Parcel, Document, Newspaper, or Passport beneath its cargo clamp,
 * flies physically across the sky straight to a player OR directly up to a 2x2 Parcel Locker (Postamat),
 * hovers while depositing the item, and flies smoothly back to the sender!
 */
public class CourierDroneEntity extends Entity {
   public static final int STATE_IDLE = 0;
   public static final int STATE_LAUNCH = 1;
   public static final int STATE_DELIVER = 2;
   public static final int STATE_RETURN = 3;

   private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(CourierDroneEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<ItemStack> DATA_CARGO = SynchedEntityData.defineId(CourierDroneEntity.class, EntityDataSerializers.ITEM_STACK);
   private static final EntityDataAccessor<String> DATA_TARGET = SynchedEntityData.defineId(CourierDroneEntity.class, EntityDataSerializers.STRING);

   public String ownerUuid = "";
   public String ownerName = "";
   public BlockPos homePos = BlockPos.ZERO;
   public BlockPos targetLockerPos = BlockPos.ZERO;
   public String targetRecipient = "";
   public boolean hasTargetLocker;
   public boolean deliveredToLocker;
   public int hoverTicks;
   public int flightTicks;
   public float rotorAngle;
   public float prevRotorAngle;

   public CourierDroneEntity(EntityType<? extends CourierDroneEntity> type, Level level) {
      super(type, level);
      this.noPhysics = false;
      this.setNoGravity(true);
   }

   @Override
   protected void defineSynchedData() {
      this.entityData.define(DATA_STATE, STATE_IDLE);
      this.entityData.define(DATA_CARGO, ItemStack.EMPTY);
      this.entityData.define(DATA_TARGET, "");
   }

   public int getDroneState() {
      return this.entityData.get(DATA_STATE);
   }

   public void setDroneState(int st) {
      this.entityData.set(DATA_STATE, st);
   }

   public ItemStack getCargo() {
      return this.entityData.get(DATA_CARGO);
   }

   public void setCargo(ItemStack s) {
      this.entityData.set(DATA_CARGO, s == null ? ItemStack.EMPTY : s.copy());
   }

   public String getTargetName() {
      return this.entityData.get(DATA_TARGET);
   }

   public void setTargetName(String name) {
      this.entityData.set(DATA_TARGET, name == null ? "" : name);
   }

   @Override
   public boolean isPickable() {
      return true;
   }

   @Override
   public boolean hurt(DamageSource source, float amount) {
      if (this.level().isClientSide || this.isRemoved()) {
         return false;
      }
      if (this.getDroneState() == STATE_IDLE && source.getEntity() instanceof ServerPlayer sp) {
         if (this.ownerUuid.isEmpty() || this.ownerUuid.equals(sp.getStringUUID()) || sp.hasPermissions(2)) {
            this.pickupBy(sp);
            return true;
         }
      }
      return false;
   }

   public void pickupBy(ServerPlayer sp) {
      ItemStack cargo = this.getCargo();
      if (!cargo.isEmpty()) {
         if (!sp.getInventory().add(cargo.copy())) {
            sp.drop(cargo.copy(), false);
         }
         this.setCargo(ItemStack.EMPTY);
      }
      ItemStack drone = new ItemStack(ModItems.COURIER_DRONE.get());
      if (!sp.getInventory().add(drone)) {
         sp.drop(drone, false);
      }
      this.level().playSound(null, this.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 1.2F);
      this.discard();
   }

   @Override
   public InteractionResult interact(Player player, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      }
      if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
         if (this.getDroneState() != STATE_IDLE) {
            return InteractionResult.CONSUME;
         }
         if (sp.isSecondaryUseActive() && (this.ownerUuid.isEmpty() || this.ownerUuid.equals(sp.getStringUUID()) || sp.hasPermissions(2))) {
            this.pickupBy(sp);
            return InteractionResult.SUCCESS;
         }
         DroneService.interact(sp, this);
      }
      return InteractionResult.sidedSuccess(this.level().isClientSide);
   }

   /** Computes the crisp hover position right in front of the center of a 2x2 Parcel Locker. */
   public static Vec3 lockerHoverPoint(ServerLevel sl, BlockPos lockerPos) {
      Direction facing = Direction.NORTH;
      if (sl.isLoaded(lockerPos)) {
         BlockState st = sl.getBlockState(lockerPos);
         if (st.hasProperty(ParcelLockerBlock.FACING)) {
            facing = st.getValue(ParcelLockerBlock.FACING);
         }
      }
      Direction right = facing.getCounterClockWise();
      double cx = lockerPos.getX() + 0.5 + right.getStepX() * 0.5 + facing.getStepX() * 1.15;
      double cy = lockerPos.getY() + 1.65;
      double cz = lockerPos.getZ() + 0.5 + right.getStepZ() * 0.5 + facing.getStepZ() * 1.15;
      return new Vec3(cx, cy, cz);
   }

   /** Computes the center of the 2x2 Parcel Locker cabinet so the hovering drone faces it cleanly. */
   public static Vec3 lockerFaceTarget(ServerLevel sl, BlockPos lockerPos) {
      Direction facing = Direction.NORTH;
      if (sl.isLoaded(lockerPos)) {
         BlockState st = sl.getBlockState(lockerPos);
         if (st.hasProperty(ParcelLockerBlock.FACING)) {
            facing = st.getValue(ParcelLockerBlock.FACING);
         }
      }
      Direction right = facing.getCounterClockWise();
      return new Vec3(
         lockerPos.getX() + 0.5 + right.getStepX() * 0.5,
         lockerPos.getY() + 1.25,
         lockerPos.getZ() + 0.5 + right.getStepZ() * 0.5
      );
   }

   private void faceToward(Vec3 target) {
      double dx = target.x - this.getX();
      double dz = target.z - this.getZ();
      if (dx * dx + dz * dz > 1.0E-4) {
         this.setYRot((float)(Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F);
      }
   }

   @Override
   public void tick() {
      super.tick();
      int st = this.getDroneState();
      this.prevRotorAngle = this.rotorAngle;
      this.rotorAngle += (st == STATE_IDLE ? 18.0F : 48.0F);
      if (this.rotorAngle > 36000.0F) {
         this.rotorAngle -= 36000.0F;
         this.prevRotorAngle -= 36000.0F;
      }

      if (this.level().isClientSide) {
         if (st != STATE_IDLE && this.tickCount % 3 == 0) {
            this.level().addParticle(ParticleTypes.CLOUD, this.getX(), this.getY() - 0.1, this.getZ(), 0, -0.04, 0);
         }
         return;
      }

      if (!(this.level() instanceof ServerLevel sl)) {
         return;
      }

      if (st == STATE_IDLE) {
         this.setDeltaMovement(Vec3.ZERO);
         return;
      }

      this.flightTicks++;
      if (this.flightTicks == 1 || this.flightTicks % 22 == 0) {
         sl.playSound(null, this.blockPosition(), (net.minecraft.sounds.SoundEvent)ru.realdocs.ModSounds.DRONE_HUM.get(), SoundSource.NEUTRAL, 0.45F, 1.0F);
      }

      if (st == STATE_LAUNCH) {
         this.noPhysics = true;
         if (this.hasTargetLocker) {
            Vec3 goal = lockerHoverPoint(sl, this.targetLockerPos);
            double dx = goal.x - this.getX();
            double dz = goal.z - this.getZ();
            double horizDist = Math.sqrt(dx * dx + dz * dz);
            double totalStartDist = Math.sqrt(this.homePos.distSqr(this.targetLockerPos));

            // Nearby Parcel Locker (<= 96 blocks): visible, continuous 3D flight all the way to the locker!
            if (totalStartDist <= 96.0) {
               double cruiseY = Math.max(this.homePos.getY(), this.targetLockerPos.getY()) + Math.min(6.5, Math.max(3.2, totalStartDist * 0.18));
               if (horizDist <= 7.5 || this.flightTicks >= 260) {
                  this.flightTicks = 0;
                  this.hoverTicks = 0;
                  this.setDroneState(STATE_DELIVER);
                  return;
               }
               double vy = Math.max(-0.22, Math.min(0.28, (cruiseY - this.getY()) * 0.16));
               double spd = Math.min(0.42, Math.max(0.22, horizDist * 0.08));
               Vec3 step = new Vec3((dx / horizDist) * spd, vy, (dz / horizDist) * spd);
               this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
               this.faceToward(goal);
               return;
            }

            // Far Parcel Locker (> 96 blocks): climb smoothly toward locker heading, then swoop in over the destination!
            Vec3 vel = new Vec3(0.0, 0.26, 0.0);
            if (horizDist > 1.0) {
               vel = vel.add((dx / horizDist) * 0.24, 0.0, (dz / horizDist) * 0.24);
               this.faceToward(goal);
            }
            this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
            if (this.flightTicks >= 38) {
               DroneService.onLaunchFinished(sl, this);
            }
            return;
         }

         // Launching toward a player
         Vec3 vel = new Vec3(0.0, 0.26, 0.0);
         ServerPlayer target = sl.getServer().getPlayerList().getPlayerByName(this.getTargetName());
         if (target != null && target.level() == sl) {
            Vec3 to = target.position().subtract(this.position());
            Vec3 horiz = new Vec3(to.x, 0, to.z);
            if (horiz.lengthSqr() > 1.0) {
               vel = vel.add(horiz.normalize().scale(0.18));
               this.faceToward(target.position());
            }
         } else {
            this.setYRot(this.getYRot() + 4.0F);
         }
         this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
         if (this.flightTicks >= 42) {
            DroneService.onLaunchFinished(sl, this);
         }
      } else if (st == STATE_DELIVER) {
         this.noPhysics = true;
         if (this.hasTargetLocker) {
            Vec3 hoverGoal = lockerHoverPoint(sl, this.targetLockerPos);
            Vec3 faceGoal = lockerFaceTarget(sl, this.targetLockerPos);
            Vec3 diff = hoverGoal.subtract(this.position());
            double dist = diff.length();

            if (this.hoverTicks > 0 || dist < 0.65 || this.flightTicks >= 130) {
               this.hoverTicks++;
               // Gentle realistic hover right in front of the 2x2 Parcel Locker!
               double bob = Math.sin(this.hoverTicks * 0.35) * 0.04;
               this.setPos(hoverGoal.x, hoverGoal.y + bob, hoverGoal.z);
               this.faceToward(faceGoal);
               if (this.hoverTicks == 10 && !this.deliveredToLocker) {
                  this.deliveredToLocker = true;
                  DroneService.completeLockerDelivery(sl, this);
               }
               if (this.hoverTicks >= 24) {
                  this.flightTicks = 0;
                  this.hoverTicks = 0;
                  this.setDroneState(STATE_RETURN);
               }
            } else {
               double spd = Math.min(dist, Math.max(0.18, Math.min(0.36, dist * 0.14)));
               Vec3 step = diff.normalize().scale(spd);
               this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
               this.faceToward(dist < 3.0 ? faceGoal : hoverGoal);
            }
            return;
         }

         ServerPlayer target = sl.getServer().getPlayerList().getPlayerByName(this.getTargetName());
         if (target == null || target.level() != sl) {
            DroneService.deliverOfflineFallback(sl, this);
            return;
         }
         Vec3 goal = target.position().add(0.0, target.getBbHeight() + 0.85, 0.0);
         Vec3 diff = goal.subtract(this.position());
         double dist = diff.length();
         if (dist < 1.1 || this.flightTicks >= 110) {
            DroneService.completeDelivery(sl, this, target);
         } else {
            Vec3 step = diff.normalize().scale(Math.min(dist, 0.34));
            this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
            this.faceToward(goal);
         }
      } else if (st == STATE_RETURN) {
         this.noPhysics = true;
         ServerPlayer sender = ru.realdocs.server.BureauService.online(sl.getServer(), this.ownerUuid);
         if (sender != null && sender.level() == sl && sender.distanceToSqr(this) <= 64.0 * 64.0) {
            Vec3 backGoal = sender.position().add(0.0, sender.getBbHeight() + 0.65, 0.0);
            Vec3 diff = backGoal.subtract(this.position());
            double dist = diff.length();
            if (dist < 1.5 || this.flightTicks >= 95) {
               DroneService.finishReturn(sl, this);
               return;
            }
            double lift = this.flightTicks < 10 ? 0.16 : 0.0;
            Vec3 step = diff.normalize().scale(Math.min(dist, 0.42)).add(0.0, lift, 0.0);
            this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
            this.faceToward(backGoal);
         } else {
            this.setPos(this.getX(), this.getY() + 0.30, this.getZ());
            this.setYRot(this.getYRot() + 6.0F);
            if (this.flightTicks >= 32) {
               DroneService.finishReturn(sl, this);
            }
         }
      }
   }

   public void dropSafely(ServerLevel sl, BlockPos at) {
      ItemStack cargo = this.getCargo();
      if (!cargo.isEmpty()) {
         sl.addFreshEntity(new ItemEntity(sl, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, cargo.copy()));
         this.setCargo(ItemStack.EMPTY);
      }
      sl.addFreshEntity(new ItemEntity(sl, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, new ItemStack(ModItems.COURIER_DRONE.get())));
   }

   @Override
   protected void readAdditionalSaveData(CompoundTag tag) {
      this.setDroneState(tag.getInt("State"));
      if (tag.contains("Cargo")) {
         this.setCargo(ItemStack.of(tag.getCompound("Cargo")));
      }
      this.setTargetName(tag.getString("Target"));
      this.ownerUuid = tag.getString("OwnerUuid");
      this.ownerName = tag.getString("OwnerName");
      this.homePos = BlockPos.of(tag.getLong("HomePos"));
      this.hasTargetLocker = tag.getBoolean("HasLocker");
      this.targetLockerPos = BlockPos.of(tag.getLong("LockerPos"));
      this.targetRecipient = tag.getString("Recipient");
      this.deliveredToLocker = tag.getBoolean("DelivLocker");
      this.hoverTicks = tag.getInt("HoverTicks");
      this.flightTicks = tag.getInt("FlightTicks");
   }

   @Override
   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putInt("State", this.getDroneState());
      ItemStack c = this.getCargo();
      if (!c.isEmpty()) {
         tag.put("Cargo", c.save(new CompoundTag()));
      }
      tag.putString("Target", this.getTargetName());
      tag.putString("OwnerUuid", this.ownerUuid);
      tag.putString("OwnerName", this.ownerName);
      tag.putLong("HomePos", this.homePos.asLong());
      tag.putBoolean("HasLocker", this.hasTargetLocker);
      tag.putLong("LockerPos", this.targetLockerPos.asLong());
      tag.putString("Recipient", this.targetRecipient);
      tag.putBoolean("DelivLocker", this.deliveredToLocker);
      tag.putInt("HoverTicks", this.hoverTicks);
      tag.putInt("FlightTicks", this.flightTicks);
   }

   @Override
   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
