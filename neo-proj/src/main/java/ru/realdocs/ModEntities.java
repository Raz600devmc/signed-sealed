package ru.realdocs;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.realdocs.blockentity.ArchiveBE;
import ru.realdocs.blockentity.GateBE;
import ru.realdocs.blockentity.TerminalBE;
import ru.realdocs.entity.PosterEntity;

public final class ModEntities {
   public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "signedsealed");
   public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, "signedsealed");
   public static final Supplier<BlockEntityType<ArchiveBE>> ARCHIVE = BLOCK_ENTITIES.register(
      "archive", () -> BlockEntityType.Builder.of(ArchiveBE::new, new Block[]{ModBlocks.ARCHIVE_SHELF.get(), ModBlocks.FILING_CABINET.get()}).build(null)
   );
   public static final Supplier<BlockEntityType<GateBE>> GATE = BLOCK_ENTITIES.register(
      "ticket_gate", () -> BlockEntityType.Builder.of(GateBE::new, new Block[]{ModBlocks.TICKET_GATE.get()}).build(null)
   );
   public static final Supplier<BlockEntityType<TerminalBE>> TERMINAL = BLOCK_ENTITIES.register(
      "terminal", () -> BlockEntityType.Builder.of(TerminalBE::new, new Block[]{ModBlocks.SCANNER.get(), ModBlocks.COMPUTER.get()}).build(null)
   );
   public static final Supplier<BlockEntityType<ru.realdocs.blockentity.ReaderBE>> READER = BLOCK_ENTITIES.register(
      "id_reader", () -> BlockEntityType.Builder.of(ru.realdocs.blockentity.ReaderBE::new, new Block[]{ModBlocks.ID_READER.get()}).build(null)
   );
   public static final Supplier<BlockEntityType<ru.realdocs.blockentity.ShutterBE>> SHUTTER = BLOCK_ENTITIES.register(
      "shutter_window", () -> BlockEntityType.Builder.of(ru.realdocs.blockentity.ShutterBE::new, new Block[]{ModBlocks.SHUTTER_WINDOW.get()}).build(null)
   );
   public static final Supplier<BlockEntityType<ru.realdocs.blockentity.AlarmBE>> ALARM = BLOCK_ENTITIES.register(
      "alarm", () -> BlockEntityType.Builder.of(ru.realdocs.blockentity.AlarmBE::new, new Block[]{ModBlocks.ALARM.get()}).build(null)
   );
   public static final Supplier<BlockEntityType<ru.realdocs.blockentity.DeskBE>> DESK = BLOCK_ENTITIES.register(
      "inspector_desk", () -> BlockEntityType.Builder.of(ru.realdocs.blockentity.DeskBE::new, new Block[]{ModBlocks.INSPECTOR_DESK.get()}).build(null)
   );
   public static final Supplier<BlockEntityType<ru.realdocs.blockentity.BarrierGateBE>> BARRIER_GATE = BLOCK_ENTITIES.register(
      "barrier_gate", () -> BlockEntityType.Builder.of(ru.realdocs.blockentity.BarrierGateBE::new, new Block[]{ModBlocks.BARRIER_GATE.get()}).build(null)
   );
   public static final Supplier<BlockEntityType<ru.realdocs.blockentity.ParcelLockerBE>> PARCEL_LOCKER = BLOCK_ENTITIES.register(
      "parcel_locker", () -> BlockEntityType.Builder.of(ru.realdocs.blockentity.ParcelLockerBE::new, new Block[]{ModBlocks.PARCEL_LOCKER.get()}).build(null)
   );
   public static final Supplier<BlockEntityType<ru.realdocs.blockentity.NewsstandBE>> NEWSSTAND = BLOCK_ENTITIES.register(
      "newsstand", () -> BlockEntityType.Builder.of(ru.realdocs.blockentity.NewsstandBE::new, new Block[]{ModBlocks.NEWSSTAND.get()}).build(null)
   );
   public static final Supplier<BlockEntityType<ru.realdocs.blockentity.QueueDisplayBE>> QUEUE_DISPLAY = BLOCK_ENTITIES.register(
      "queue_display", () -> BlockEntityType.Builder.of(ru.realdocs.blockentity.QueueDisplayBE::new, new Block[]{ModBlocks.QUEUE_DISPLAY.get(), ModBlocks.QUEUE_TERMINAL.get()}).build(null)
   );
   public static final Supplier<BlockEntityType<ru.realdocs.blockentity.MultiPartBE>> MULTI_PART = BLOCK_ENTITIES.register(
      "multi_part", () -> BlockEntityType.Builder.of(ru.realdocs.blockentity.MultiPartBE::new, new Block[]{ModBlocks.MULTI_PART.get()}).build(null)
   );
   public static final Supplier<EntityType<ru.realdocs.entity.CourierDroneEntity>> COURIER_DRONE = ENTITIES.register(
      "courier_drone",
      () -> EntityType.Builder.<ru.realdocs.entity.CourierDroneEntity>of(ru.realdocs.entity.CourierDroneEntity::new, MobCategory.MISC)
            .sized(0.75F, 0.55F)
            .clientTrackingRange(12)
            .updateInterval(2)
            .build("courier_drone")
   );
   public static final Supplier<EntityType<ru.realdocs.entity.BorderGuardEntity>> BORDER_GUARD = ENTITIES.register(
      "border_guard",
      () -> EntityType.Builder.<ru.realdocs.entity.BorderGuardEntity>of(ru.realdocs.entity.BorderGuardEntity::new, MobCategory.MISC)
            .sized(0.6F, 1.8F)
            .clientTrackingRange(10)
            .build("border_guard")
   );
   public static final Supplier<EntityType<PosterEntity>> POSTER = ENTITIES.register(
      "poster",
      () -> EntityType.Builder.<PosterEntity>of(PosterEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(20).build("poster")
   );

   public static final Supplier<EntityType<ru.realdocs.entity.NoticeBoardEntity>> NOTICE_BOARD = ENTITIES.register(
      "notice_board",
      () -> EntityType.Builder.<ru.realdocs.entity.NoticeBoardEntity>of(ru.realdocs.entity.NoticeBoardEntity::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .clientTrackingRange(10)
            .updateInterval(20)
            .build("notice_board")
   );
   public static final Supplier<EntityType<ru.realdocs.entity.DocFrameEntity>> DOC_FRAME = ENTITIES.register(
      "doc_frame",
      () -> EntityType.Builder.<ru.realdocs.entity.DocFrameEntity>of(ru.realdocs.entity.DocFrameEntity::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .clientTrackingRange(10)
            .updateInterval(20)
            .build("doc_frame")
   );

   private ModEntities() {
   }
}
