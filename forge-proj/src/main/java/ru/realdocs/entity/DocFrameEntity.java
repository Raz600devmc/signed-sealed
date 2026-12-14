package ru.realdocs.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import ru.realdocs.L;
import ru.realdocs.ModEntities;
import ru.realdocs.ModItems;
import ru.realdocs.ModSounds;
import ru.realdocs.Plat;
import ru.realdocs.blockentity.ArchiveBE;
import ru.realdocs.net.ArchivePackets;
import ru.realdocs.net.Net;
import ru.realdocs.server.PaperService;

/**
 * Wall-mounted diploma / license / decree / passport display frame!
 * - Right-click with any document/passport/newspaper/envelope to frame it
 * - Right-click empty hand to inspect/read the framed document in full detail
 * - Sneak + right-click to cycle 3 frame styles (Walnut+Brass / Steel+Chrome / Mahogany+Gold) x 2 sizes!
 */
public class DocFrameEntity extends Entity {
   private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(DocFrameEntity.class, EntityDataSerializers.ITEM_STACK);
   private static final EntityDataAccessor<Integer> DIR = SynchedEntityData.defineId(DocFrameEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> STYLE = SynchedEntityData.defineId(DocFrameEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(DocFrameEntity.class, EntityDataSerializers.INT);

   private BlockPos attach = BlockPos.ZERO;
   private int check;

   public DocFrameEntity(EntityType<? extends DocFrameEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   public static DocFrameEntity create(Level level, BlockPos wall, Direction face, ItemStack initial) {
      DocFrameEntity e = new DocFrameEntity(ModEntities.DOC_FRAME.get(), level);
      e.attach = wall.immutable();
      e.entityData.set(DIR, face.get3DDataValue());
      e.entityData.set(STYLE, 0);
      e.entityData.set(SIZE, 1);
      e.entityData.set(ITEM, initial.isEmpty() ? ItemStack.EMPTY : initial.copyWithCount(1));
      e.placeAt();
      return e;
   }

   @Override
   protected void defineSynchedData() {
      this.entityData.define(ITEM, ItemStack.EMPTY);
      this.entityData.define(DIR, Direction.SOUTH.get3DDataValue());
      this.entityData.define(STYLE, 0);
      this.entityData.define(SIZE, 1);
   }

   @Override
   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public ItemStack item() {
      return this.entityData.get(ITEM);
   }

   public Direction facing() {
      Direction d = Direction.from3DDataValue(this.entityData.get(DIR));
      return d.getAxis().isHorizontal() ? d : Direction.SOUTH;
   }

   public int style() {
      return Math.floorMod(this.entityData.get(STYLE), 3);
   }

   public int frameSize() {
      return this.entityData.get(SIZE) >= 2 ? 2 : 1;
   }

   public float frameW() {
      return this.frameSize() == 2 ? 1.12F : 0.74F;
   }

   public float frameH() {
      return this.frameSize() == 2 ? 1.48F : 0.96F;
   }

   private void placeAt() {
      Direction f = this.facing();
      double x = this.attach.getX() + 0.5 + f.getStepX() * 0.525;
      double y = this.attach.getY() + 0.5 + (this.frameSize() == 2 ? 0.24 : 0.0);
      double z = this.attach.getZ() + 0.5 + f.getStepZ() * 0.525;
      this.setPos(x, y, z);
      this.setYRot(f.toYRot());
   }

   @Override
   protected AABB makeBoundingBox() {
      Direction f = this.facing();
      double hw = this.frameW() / 2.0;
      double hh = this.frameH() / 2.0;
      double t = 0.045;
      double ex = f.getAxis() == Direction.Axis.X ? t : hw;
      double ez = f.getAxis() == Direction.Axis.Z ? t : hw;
      Vec3 c = this.position();
      return new AABB(c.x - ex, c.y - hh, c.z - ez, c.x + ex, c.y + hh, c.z + ez);
   }

   @Override
   public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
      super.onSyncedDataUpdated(key);
      if (DIR.equals(key) || SIZE.equals(key)) {
         this.setBoundingBox(this.makeBoundingBox());
      }
   }

   public boolean survives() {
      return this.level().getBlockState(this.attach).isFaceSturdy(this.level(), this.attach, this.facing());
   }

   @Override
   public void tick() {
      super.tick();
      if (!this.level().isClientSide && this.check++ % 40 == 0 && !this.survives()) {
         this.dropAll();
      }
   }

   private void dropAll() {
      if (!this.isRemoved()) {
         ItemStack it = this.item();
         if (!it.isEmpty()) {
            this.spawnAtLocation(it.copy(), 0.0F);
         }
         this.spawnAtLocation(new ItemStack(ModItems.DOC_FRAME.get()), 0.0F);
         this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.PAPER.get(), SoundSource.BLOCKS, 0.85F, 0.85F);
         this.discard();
      }
   }

   @Override
   public boolean isPickable() {
      return true;
   }

   @Override
   public boolean isAttackable() {
      return true;
   }

   @Override
   public boolean hurt(DamageSource source, float amount) {
      if (this.isInvulnerableTo(source)) return false;
      if (!this.level().isClientSide) {
         ItemStack it = this.item();
         if (!it.isEmpty()) {
            // First punch takes out the framed document; punching an empty frame breaks the frame itself!
            this.entityData.set(ITEM, ItemStack.EMPTY);
            this.spawnAtLocation(it.copy(), 0.0F);
            this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.PAPER.get(), SoundSource.BLOCKS, 0.85F, 1.0F);
         } else {
            this.dropAll();
         }
      }
      return true;
   }

   @Override
   public InteractionResult interact(Player player, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
      if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
         ItemStack held = sp.getMainHandItem();
         if (sp.isSecondaryUseActive()) {
            // Cycle 3 styles x 2 sizes (6 states total)
            int cur = this.style() + (this.frameSize() == 2 ? 3 : 0);
            int next = (cur + 1) % 6;
            this.entityData.set(STYLE, next % 3);
            this.entityData.set(SIZE, next >= 3 ? 2 : 1);
            this.placeAt();
            this.setBoundingBox(this.makeBoundingBox());
            this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.CLICK.get(), SoundSource.BLOCKS, 0.7F, 1.15F);
            String[] sNames = {L.k("Орех и латунь"), L.k("Сталь и хром"), L.k("Красное дерево и золото")};
            sp.displayClientMessage(
               L.c(L.k("Рамка: ") + sNames[next % 3] + (next >= 3 ? " (L)" : " (M)")).withStyle(ChatFormatting.YELLOW), true
            );
            return InteractionResult.SUCCESS;
         }

         if (!held.isEmpty() && ArchiveBE.fits(held)) {
            ItemStack prev = this.item();
            this.entityData.set(ITEM, held.split(1));
            if (!prev.isEmpty()) {
               if (!sp.getInventory().add(prev.copy())) {
                  sp.drop(prev.copy(), false);
               }
            }
            this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.PAPER.get(), SoundSource.BLOCKS, 0.9F, 1.05F);
            sp.displayClientMessage(L.c(L.k("Документ вставлен в настенную рамку.")).withStyle(ChatFormatting.GREEN), true);
            return InteractionResult.SUCCESS;
         }

         ItemStack inside = this.item();
         if (!inside.isEmpty()) {
            Net.sendTo(sp, new ArchivePackets.ViewItem(Plat.saveStack(inside.copy(), sp.level())));
         } else {
            sp.displayClientMessage(L.c(L.k("Нажмите ПКМ с документом, паспортом или газетой, чтобы вставить в рамку.")).withStyle(ChatFormatting.GRAY), true);
         }
      }
      return InteractionResult.sidedSuccess(this.level().isClientSide);
   }

   @Override
   public ItemStack getPickResult() {
      return new ItemStack(ModItems.DOC_FRAME.get());
   }

   @Override
   public boolean shouldRenderAtSqrDistance(double d) {
      return d < 64.0 * 64.0;
   }

   @Override
   protected void readAdditionalSaveData(CompoundTag t) {
      this.attach = new BlockPos(t.getInt("AX"), t.getInt("AY"), t.getInt("AZ"));
      this.entityData.set(DIR, t.getInt("Dir"));
      this.entityData.set(STYLE, t.getInt("Style"));
      this.entityData.set(SIZE, Math.max(1, t.getInt("Size")));
      this.entityData.set(ITEM, Plat.loadStack(t.getCompound("Item"), this.level()));
      this.placeAt();
   }

   @Override
   protected void addAdditionalSaveData(CompoundTag t) {
      t.putInt("AX", this.attach.getX());
      t.putInt("AY", this.attach.getY());
      t.putInt("AZ", this.attach.getZ());
      t.putInt("Dir", this.entityData.get(DIR));
      t.putInt("Style", this.style());
      t.putInt("Size", this.frameSize());
      t.put("Item", Plat.saveStack(this.item(), this.level()));
   }
}
