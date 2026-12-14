package ru.realdocs;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.realdocs.block.ArchiveBlock;
import ru.realdocs.block.MailboxBlock;
import ru.realdocs.block.TerminalBlock;
import ru.realdocs.block.TicketGateBlock;
import ru.realdocs.block.PrinterBlock;
import ru.realdocs.block.ShredderBlock;

public final class ModBlocks {
   public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, "signedsealed");
   public static final DeferredHolder<Block, Block> PRINTER = BLOCKS.register("printer", () -> new PrinterBlock(office()));
   public static final DeferredHolder<Block, Block> SHREDDER = BLOCKS.register("shredder", () -> new ShredderBlock(office()));
   public static final DeferredHolder<Block, Block> MAILBOX = BLOCKS.register("mailbox", () -> new MailboxBlock(office()));
   public static final DeferredHolder<Item, Item> MAILBOX_ITEM = ModItems.ITEMS
      .register("mailbox", () -> new BlockItem((Block)MAILBOX.get(), new Properties()));
   public static final DeferredHolder<Block, Block> TICKET_GATE = BLOCKS.register("ticket_gate", () -> new TicketGateBlock(office()));
   public static final DeferredHolder<Block, Block> ARCHIVE_SHELF = BLOCKS.register(
      "archive_shelf", () -> new ArchiveBlock(wood(), 12, 0.0, 0.0, 2.0, 16.0, 16.0, 16.0)
   );
   public static final DeferredHolder<Block, Block> FILING_CABINET = BLOCKS.register(
      "filing_cabinet", () -> new ArchiveBlock(office(), 48, 1.0, 0.0, 1.0, 15.0, 16.0, 15.0)
   );
   public static final DeferredHolder<Block, Block> ID_READER = BLOCKS.register("id_reader", () -> new ru.realdocs.block.ReaderBlock(office()));
   public static final DeferredHolder<Block, Block> SCANNER = BLOCKS.register("scanner", () -> new TerminalBlock(office(), true, 1.0, 0.0, 2.0, 15.0, 5.0, 14.0));
   public static final DeferredHolder<Block, Block> COMPUTER = BLOCKS.register("computer", () -> new TerminalBlock(office(), false, 0.5, 0.0, 0.5, 15.5, 14.0, 15.5));
   public static final DeferredHolder<Block, Block> SHUTTER_WINDOW = BLOCKS.register("shutter_window", () -> new ru.realdocs.block.ShutterWindowBlock(office()));
   public static final DeferredHolder<Block, Block> ALARM = BLOCKS.register(
      "alarm", () -> new ru.realdocs.block.AlarmBlock(office().lightLevel(s -> s.getValue(ru.realdocs.block.AlarmBlock.ACTIVE) ? 14 : 0))
   );
   public static final DeferredHolder<Block, Block> INSPECTOR_DESK = BLOCKS.register("inspector_desk", () -> new ru.realdocs.block.InspectorDeskBlock(wood()));
   public static final DeferredHolder<Block, Block> BARRIER_GATE = BLOCKS.register("barrier_gate", () -> new ru.realdocs.block.BarrierGateBlock(office()));
   public static final DeferredHolder<Block, Block> PARCEL_LOCKER = BLOCKS.register("parcel_locker", () -> new ru.realdocs.block.ParcelLockerBlock(office()));
   public static final DeferredHolder<Block, Block> NEWSSTAND = BLOCKS.register("newsstand", () -> new ru.realdocs.block.NewsstandBlock(office()));
   public static final DeferredHolder<Block, Block> QUEUE_TERMINAL = BLOCKS.register("queue_terminal", () -> new ru.realdocs.block.QueueTerminalBlock(office()));
   public static final DeferredHolder<Block, Block> QUEUE_DISPLAY = BLOCKS.register("queue_display", () -> new ru.realdocs.block.QueueDisplayBlock(office().lightLevel(s -> 8)));
   public static final DeferredHolder<Block, Block> BARRIER_ARM = BLOCKS.register(
      "barrier_arm",
      () -> new ru.realdocs.block.BarrierArmBlock(
         net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
            .mapColor(MapColor.NONE)
            .strength(-1.0F, 3600000.0F)
            .noLootTable()
            .noOcclusion()
      )
   );
   public static final DeferredHolder<Block, Block> MULTI_PART = BLOCKS.register(
      "multi_part",
      () -> new ru.realdocs.block.MultiPartBlock(
         net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noLootTable()
            .noOcclusion()
            .isViewBlocking((s, l, p) -> false)
      )
   );
   public static final DeferredHolder<Item, Item> TICKET_GATE_ITEM = ModItems.ITEMS.register("ticket_gate", () -> new BlockItem((Block)TICKET_GATE.get(), new Properties()));
   public static final DeferredHolder<Item, Item> ARCHIVE_SHELF_ITEM = ModItems.ITEMS.register("archive_shelf", () -> new BlockItem((Block)ARCHIVE_SHELF.get(), new Properties()));
   public static final DeferredHolder<Item, Item> FILING_CABINET_ITEM = ModItems.ITEMS.register("filing_cabinet", () -> new BlockItem((Block)FILING_CABINET.get(), new Properties()));
   public static final DeferredHolder<Item, Item> ID_READER_ITEM = ModItems.ITEMS.register("id_reader", () -> new BlockItem((Block)ID_READER.get(), new Properties()));
   public static final DeferredHolder<Item, Item> SCANNER_ITEM = ModItems.ITEMS.register("scanner", () -> new BlockItem((Block)SCANNER.get(), new Properties()));
   public static final DeferredHolder<Item, Item> COMPUTER_ITEM = ModItems.ITEMS.register("computer", () -> new BlockItem((Block)COMPUTER.get(), new Properties()));
   public static final DeferredHolder<Item, Item> PRINTER_ITEM = ModItems.ITEMS
      .register("printer", () -> new BlockItem((Block)PRINTER.get(), new Properties()));
   public static final DeferredHolder<Item, Item> SHREDDER_ITEM = ModItems.ITEMS
      .register("shredder", () -> new BlockItem((Block)SHREDDER.get(), new Properties()));
   public static final DeferredHolder<Item, Item> SHUTTER_WINDOW_ITEM = ModItems.ITEMS.register("shutter_window", () -> new BlockItem((Block)SHUTTER_WINDOW.get(), new Properties()));
   public static final DeferredHolder<Item, Item> ALARM_ITEM = ModItems.ITEMS.register("alarm", () -> new BlockItem((Block)ALARM.get(), new Properties()));
   public static final DeferredHolder<Item, Item> INSPECTOR_DESK_ITEM = ModItems.ITEMS.register("inspector_desk", () -> new BlockItem((Block)INSPECTOR_DESK.get(), new Properties()));
   public static final DeferredHolder<Item, Item> BARRIER_GATE_ITEM = ModItems.ITEMS.register("barrier_gate", () -> new BlockItem((Block)BARRIER_GATE.get(), new Properties()));
   public static final DeferredHolder<Item, Item> PARCEL_LOCKER_ITEM = ModItems.ITEMS.register("parcel_locker", () -> new BlockItem((Block)PARCEL_LOCKER.get(), new Properties()));
   public static final DeferredHolder<Item, Item> NEWSSTAND_ITEM = ModItems.ITEMS.register("newsstand", () -> new BlockItem((Block)NEWSSTAND.get(), new Properties()));
   public static final DeferredHolder<Item, Item> QUEUE_TERMINAL_ITEM = ModItems.ITEMS.register("queue_terminal", () -> new BlockItem((Block)QUEUE_TERMINAL.get(), new Properties()));
   public static final DeferredHolder<Item, Item> QUEUE_DISPLAY_ITEM = ModItems.ITEMS.register("queue_display", () -> new BlockItem((Block)QUEUE_DISPLAY.get(), new Properties()));

   private ModBlocks() {
   }

   private static net.minecraft.world.level.block.state.BlockBehaviour.Properties wood() {
      return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
         .mapColor(MapColor.WOOD)
         .strength(2.0F, 3.0F)
         .sound(SoundType.WOOD)
         .noOcclusion();
   }

   private static net.minecraft.world.level.block.state.BlockBehaviour.Properties office() {
      return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
         .mapColor(MapColor.METAL)
         .strength(2.0F, 6.0F)
         .sound(SoundType.METAL)
         .noOcclusion()
         .requiresCorrectToolForDrops();
   }
}
