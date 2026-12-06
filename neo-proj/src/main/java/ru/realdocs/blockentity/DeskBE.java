package ru.realdocs.blockentity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.ModEntities;
import ru.realdocs.data.DocStore;
import ru.realdocs.item.StampItem;
import ru.realdocs.model.StampModel;
import ru.realdocs.server.DocService;

/** Inspector's desk: 4 upright stamp slots and up to 6 papers/documents displayed right on the tabletop. */
public class DeskBE extends OfficeBE {
   public static final int STAMP_SLOTS = 4;
   public static final int PAPER_SLOTS = 6;
   public final ItemStack[] stamps = new ItemStack[]{ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
   public final List<ItemStack> papers = new ArrayList<>();

   /** Client-side rendering data. */
   public final int[] stampColors = new int[STAMP_SLOTS];
   public int[] paperVisual = new int[0];
   public ItemStack topPaper = ItemStack.EMPTY;

   public DeskBE(BlockPos pos, BlockState state) {
      super(ModEntities.DESK.get(), pos, state);
   }

   public static boolean fitsPaper(ItemStack s) {
      return ArchiveBE.fits(s);
   }

   public static boolean fitsStamp(ItemStack s) {
      return s.getItem() instanceof StampItem;
   }

   public int stampColorOf(ItemStack s) {
      if (s.isEmpty()) {
         return 0;
      }
      int rgb = 0x264B96;
      if (this.level != null && !this.level.isClientSide && this.level.getServer() != null) {
         String id = DocService.stampId(s);
         StampModel sm = DocStore.get(this.level.getServer()).stamps.get(id);
         if (sm != null) {
            rgb = sm.color & 0xFFFFFF;
         }
      }
      return 0xFF000000 | rgb;
   }

   @Override
   protected void writeClient(CompoundTag t) {
      int[] sc = new int[STAMP_SLOTS];
      for (int i = 0; i < STAMP_SLOTS; i++) {
         sc[i] = stampColorOf(this.stamps[i]);
      }
      t.putIntArray("StampCols", sc);

      int[] pv = new int[this.papers.size()];
      for (int i = 0; i < pv.length; i++) {
         pv[i] = ArchiveBE.visualOf(this.papers.get(i));
      }
      t.putIntArray("PaperVis", pv);
   }

   @Override
   protected void readClient(CompoundTag t) {
      int[] sc = t.getIntArray("StampCols");
      for (int i = 0; i < STAMP_SLOTS; i++) {
         this.stampColors[i] = i < sc.length ? sc[i] : 0;
      }
      this.paperVisual = t.getIntArray("PaperVis");
   }

   @Override
   public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
      CompoundTag t = super.getUpdateTag(reg);
      ItemStack top = this.papers.isEmpty() ? ItemStack.EMPTY : this.papers.get(this.papers.size() - 1);
      if (!top.isEmpty()) {
         t.put("TopPaper", top.saveOptional(reg));
      }
      return t;
   }

   @Override
   protected void loadAdditional(CompoundTag t, HolderLookup.Provider reg) {
      super.loadAdditional(t, reg);
      if (t.contains("ClientOnly")) {
         this.topPaper = t.contains("TopPaper", 10) ? ItemStack.parseOptional(reg, t.getCompound("TopPaper")) : ItemStack.EMPTY;
      }
   }

   @Override
   protected void writeData(CompoundTag t, HolderLookup.Provider reg) {
      ListTag sl = new ListTag();
      for (int i = 0; i < STAMP_SLOTS; i++) {
         sl.add(this.stamps[i].saveOptional(reg));
      }
      t.put("Stamps", sl);

      ListTag pl = new ListTag();
      for (ItemStack s : this.papers) {
         if (!s.isEmpty()) {
            pl.add(s.save(reg));
         }
      }
      t.put("Papers", pl);
   }

   @Override
   protected void readData(CompoundTag t, HolderLookup.Provider reg) {
      ListTag sl = t.getList("Stamps", 10);
      for (int i = 0; i < STAMP_SLOTS; i++) {
         this.stamps[i] = i < sl.size() ? ItemStack.parseOptional(reg, sl.getCompound(i)) : ItemStack.EMPTY;
      }
      this.papers.clear();
      ListTag pl = t.getList("Papers", 10);
      for (int i = 0; i < pl.size() && this.papers.size() < PAPER_SLOTS; i++) {
         ItemStack s = ItemStack.parseOptional(reg, pl.getCompound(i));
         if (!s.isEmpty()) {
            this.papers.add(s);
         }
      }
   }
}
