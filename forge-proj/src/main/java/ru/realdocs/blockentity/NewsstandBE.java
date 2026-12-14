package ru.realdocs.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.ModEntities;

/**
 * Street Press Stand / Newspaper Kiosk:
 * displays the live front page of the stocked published newspaper and sells copies for an optional fee!
 */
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
   public net.minecraft.world.phys.AABB getRenderBoundingBox() {
      return new net.minecraft.world.phys.AABB(this.worldPosition).inflate(2.5);
   }

   @Override
   protected void writeClient(CompoundTag t) {
      if (!this.edition.isEmpty() && (this.unlimited || this.stock > 0)) {
         t.put("Ed", this.edition.save(new CompoundTag()));
      }
      t.putInt("Stock", this.unlimited ? 99 : this.stock);
   }

   @Override
   protected void readClient(CompoundTag t) {
      this.edition = t.contains("Ed", 10) ? ItemStack.of(t.getCompound("Ed")) : ItemStack.EMPTY;
      this.stock = t.getInt("Stock");
   }

   @Override
   protected void writeData(CompoundTag t) {
      if (!this.edition.isEmpty()) {
         t.put("Ed", this.edition.save(new CompoundTag()));
      }
      t.putInt("Stock", this.stock);
      t.putBoolean("Unlim", this.unlimited);
      t.putString("PriceItem", this.priceItem);
      t.putInt("PriceCnt", this.priceCount);
      t.putInt("Vault", this.vaultCount);
      t.putInt("Sold", this.soldCount);
   }

   @Override
   protected void readData(CompoundTag t) {
      this.edition = t.contains("Ed", 10) ? ItemStack.of(t.getCompound("Ed")) : ItemStack.EMPTY;
      this.stock = Math.max(0, t.getInt("Stock"));
      this.unlimited = t.getBoolean("Unlim");
      this.priceItem = t.contains("PriceItem") ? t.getString("PriceItem") : "minecraft:emerald";
      this.priceCount = Math.max(0, t.getInt("PriceCnt"));
      this.vaultCount = Math.max(0, t.getInt("Vault"));
      this.soldCount = Math.max(0, t.getInt("Sold"));
   }
}
