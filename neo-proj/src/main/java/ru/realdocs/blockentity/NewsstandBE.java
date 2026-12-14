package ru.realdocs.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.ModEntities;

public class NewsstandBE extends OfficeBE {
   public ItemStack edition = ItemStack.EMPTY;
   public int stock = 0;
   public boolean unlimited = false;
   public String priceItem = "minecraft:emerald";
   public int priceCount = 0;
   public int vaultCount = 0;
   public int soldCount = 0;

   public NewsstandBE(BlockPos pos, BlockState state) {
      super(ModEntities.NEWSSTAND.get(), pos, state);
   }

   @Override
   public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
      CompoundTag t = super.getUpdateTag(reg);
      if (!this.edition.isEmpty() && (this.unlimited || this.stock > 0)) {
         t.put("Ed", this.edition.saveOptional(reg));
      }
      t.putInt("Stock", this.unlimited ? 99 : this.stock);
      return t;
   }

   @Override
   protected void loadAdditional(CompoundTag t, HolderLookup.Provider reg) {
      super.loadAdditional(t, reg);
      if (t.contains("ClientOnly")) {
         this.edition = t.contains("Ed", 10) ? ItemStack.parseOptional(reg, t.getCompound("Ed")) : ItemStack.EMPTY;
         this.stock = t.getInt("Stock");
      }
   }

   @Override
   protected void writeData(CompoundTag t, HolderLookup.Provider reg) {
      if (!this.edition.isEmpty()) {
         t.put("Ed", this.edition.saveOptional(reg));
      }
      t.putInt("Stock", this.stock);
      t.putBoolean("Unlim", this.unlimited);
      t.putString("PriceItem", this.priceItem);
      t.putInt("PriceCnt", this.priceCount);
      t.putInt("Vault", this.vaultCount);
      t.putInt("Sold", this.soldCount);
   }

   @Override
   protected void readData(CompoundTag t, HolderLookup.Provider reg) {
      this.edition = t.contains("Ed", 10) ? ItemStack.parseOptional(reg, t.getCompound("Ed")) : ItemStack.EMPTY;
      this.stock = Math.max(0, t.getInt("Stock"));
      this.unlimited = t.getBoolean("Unlim");
      this.priceItem = t.contains("PriceItem") ? t.getString("PriceItem") : "minecraft:emerald";
      this.priceCount = Math.max(0, t.getInt("PriceCnt"));
      this.vaultCount = Math.max(0, t.getInt("Vault"));
      this.soldCount = Math.max(0, t.getInt("Sold"));
   }
}
