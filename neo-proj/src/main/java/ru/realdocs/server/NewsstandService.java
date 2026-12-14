package ru.realdocs.server;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import ru.realdocs.L;
import ru.realdocs.ModSounds;
import ru.realdocs.blockentity.NewsstandBE;
import ru.realdocs.item.NewspaperItem;

/** Server-side logic for the Street Press Stand (Newsstand): stocking editions, selling issues, collecting vault. */
public final class NewsstandService {
   private NewsstandService() {
   }

   private static NewsstandBE at(ServerPlayer sp, BlockPos pos) {
      if (!(sp.level() instanceof ServerLevel sl) || !sl.isLoaded(pos)) return null;
      if (sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) return null;
      return sl.getBlockEntity(pos) instanceof NewsstandBE be ? be : null;
   }

   public static void interact(ServerPlayer sp, BlockPos pos) {
      NewsstandBE be = at(sp, pos);
      if (be == null) return;
      ItemStack held = sp.getMainHandItem();

      // Sneak + right-click (owner/members): open management screen
      if (sp.isSecondaryUseActive() && be.canUse(sp)) {
         sendGui(sp, pos, be);
         return;
      }

      // Owner/member holding a Newspaper: restock directly!
      if (!held.isEmpty() && held.getItem() instanceof NewspaperItem && be.canUse(sp)) {
         int added = held.getCount();
         if (be.edition.isEmpty() || !ItemStack.isSameItemSameComponents(be.edition, held)) {
            // Return previous remaining stock to owner if replacing with a newer issue
            if (!be.edition.isEmpty() && !be.unlimited && be.stock > 0) {
               int left = be.stock;
               while (left > 0) {
                  int k = Math.min(left, be.edition.getMaxStackSize());
                  PaperService.give(sp, be.edition.copyWithCount(k));
                  left -= k;
               }
            }
            be.edition = held.copyWithCount(1);
            be.stock = added;
         } else {
            be.stock = Math.min(512, be.stock + added);
         }
         if (!sp.getAbilities().instabuild) {
            held.setCount(0);
         }
         be.sync();
         sp.level().playSound(null, pos, (SoundEvent)ModSounds.PAPER.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
         DocService.ok(sp, L.k("Киоск пополнен! В наличии: ") + (be.unlimited ? "∞" : be.stock) + " (" + L.s(be.edition.getHoverName()) + ")");
         return;
      }

      // Citizen buying / taking a fresh newspaper issue!
      if (be.edition.isEmpty() || (!be.unlimited && be.stock <= 0)) {
         if (be.canUse(sp)) {
            sendGui(sp, pos, be);
         } else {
            sp.displayClientMessage(L.c(L.k("Киоск пуст — свежий выпуск ещё не завезли.")).withStyle(ChatFormatting.YELLOW), true);
         }
         return;
      }

      if (FeeUtil.active(be.priceItem, be.priceCount)) {
         if (!FeeUtil.charge(sp, be.priceItem, be.priceCount)) {
            sp.level().playSound(null, pos, (SoundEvent)ModSounds.READER_DENY.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
            sp.displayClientMessage(L.c(L.k("Цена газеты: ") + FeeUtil.format(be.priceItem, be.priceCount)).withStyle(ChatFormatting.RED), true);
            return;
         }
         be.vaultCount += be.priceCount;
         sp.level().playSound(null, pos, (SoundEvent)ModSounds.CASH.get(), SoundSource.BLOCKS, 0.85F, 1.05F);
      }

      if (!be.unlimited) {
         be.stock = Math.max(0, be.stock - 1);
      }
      be.soldCount++;
      be.sync();
      PaperService.give(sp, be.edition.copyWithCount(1));
      sp.level().playSound(null, pos, (SoundEvent)ModSounds.PAPER.get(), SoundSource.BLOCKS, 0.85F, 1.05F);
      sp.displayClientMessage(L.c(L.k("Куплен свежий выпуск: ") + L.s(be.edition.getHoverName())).withStyle(ChatFormatting.GREEN), true);
   }

   public static void sendGui(ServerPlayer sp, BlockPos pos, NewsstandBE be) {
      CompoundTag out = new CompoundTag();
      out.putLong("Pos", pos.asLong());
      out.putString("Owner", be.ownerName);
      out.putString("Members", be.membersText());
      out.putString("Edition", be.edition.isEmpty() ? "" : L.s(be.edition.getHoverName()));
      out.putInt("Stock", be.stock);
      out.putBoolean("Unlim", be.unlimited);
      out.putString("PriceItem", be.priceItem);
      out.putInt("PriceCnt", be.priceCount);
      out.putString("PriceText", FeeUtil.format(be.priceItem, be.priceCount));
      out.putInt("Vault", be.vaultCount);
      out.putString("VaultText", FeeUtil.format(be.priceItem, be.vaultCount));
      out.putInt("Sold", be.soldCount);
      out.putBoolean("IsOwner", be.isOwner(sp));
      out.putBoolean("CanUnlim", sp.getAbilities().instabuild || sp.hasPermissions(2));
      BureauService.send(sp, "newsstand", out);
   }

   public static void handle(ServerPlayer sp, String action, CompoundTag t) {
      BlockPos pos = BlockPos.of(t.getLong("Pos"));
      NewsstandBE be = at(sp, pos);
      if (be == null || !be.canUse(sp)) return;

      if ("news_save".equals(action)) {
         String pi = FeeUtil.cleanItem(t.getString("PriceItem"));
         int pc = Math.max(0, Math.min(64, t.getInt("PriceCnt")));
         be.priceItem = pi.isEmpty() ? FeeUtil.DEFAULT_ITEM : pi;
         be.priceCount = pc;
         if (sp.getAbilities().instabuild || sp.hasPermissions(2)) {
            be.unlimited = t.getBoolean("Unlim");
         }
         if (be.isOwner(sp)) {
            be.setMembers(t.getString("Members"));
         }
         be.sync();
         DocService.ok(sp, L.k("Настройки киоска сохранены."));
         sendGui(sp, pos, be);
      } else if ("news_collect".equals(action)) {
         if (be.vaultCount > 0) {
            FeeUtil.giveCurrency(sp, be.priceItem, be.vaultCount);
            be.vaultCount = 0;
            be.sync();
            sp.level().playSound(null, pos, (SoundEvent)ModSounds.CASH.get(), SoundSource.BLOCKS, 0.9F, 1.05F);
            DocService.ok(sp, L.k("Выручка киоска собрана!"));
         }
         sendGui(sp, pos, be);
      } else if ("news_clear".equals(action)) {
         if (!be.edition.isEmpty() && !be.unlimited && be.stock > 0) {
            int left = be.stock;
            while (left > 0) {
               int k = Math.min(left, be.edition.getMaxStackSize());
               PaperService.give(sp, be.edition.copyWithCount(k));
               left -= k;
            }
         }
         be.edition = ItemStack.EMPTY;
         be.stock = 0;
         be.sync();
         sendGui(sp, pos, be);
      }
   }
}
