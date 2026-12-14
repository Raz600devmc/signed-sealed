package ru.realdocs.entity;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import ru.realdocs.ModItems;
import ru.realdocs.server.DroneService;

/**
 * Autonomous 3D postal Courier Drone:
 * carries an Envelope or Parcel beneath its cargo clamp, launches into the sky,
 * flies to the recipient player (or delivers to their mailbox if offline), and returns to sender.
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
         Vec3 vel = new Vec3(0.0, 0.26, 0.0);
         ServerPlayer target = sl.getServer().getPlayerList().getPlayerByName(this.getTargetName());
         if (target != null && target.level() == sl) {
            Vec3 to = target.position().subtract(this.position());
            Vec3 horiz = new Vec3(to.x, 0, to.z);
            if (horiz.lengthSqr() > 1.0) {
               vel = vel.add(horiz.normalize().scale(0.18));
            }
         }
         this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
         this.setYRot(this.getYRot() + 4.0F);
         if (this.flightTicks >= 42) {
            DroneService.onLaunchFinished(sl, this);
         }
      } else if (st == STATE_DELIVER) {
         this.noPhysics = true;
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
            this.setYRot((float)(Math.atan2(diff.z, diff.x) * 180.0 / Math.PI) - 90.0F);
         }
      } else if (st == STATE_RETURN) {
         this.noPhysics = true;
         this.setPos(this.getX(), this.getY() + 0.30, this.getZ());
         this.setYRot(this.getYRot() + 6.0F);
         if (this.flightTicks >= 32) {
            DroneService.finishReturn(sl, this);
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
      tag.putInt("FlightTicks", this.flightTicks);
   }

   @Override
   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
