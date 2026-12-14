package ru.realdocs.server;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ru.realdocs.L;

/**
 * Unified item-based economy helper (works with emeralds, gold, diamonds, or any modded coin item ID).
 */
public final class FeeUtil {
   public static final String DEFAULT_ITEM = "minecraft:emerald";

   private FeeUtil() {
   }

   public static String cleanItem(String id) {
      if (id == null) return "";
      String s = id.trim().toLowerCase(java.util.Locale.ROOT);
      if (s.isEmpty()) return "";
      if (!s.contains(":")) {
         s = "minecraft:" + s;
      }
      return s.length() > 64 ? s.substring(0, 64) : s;
   }

   public static Item resolve(String id) {
      String c = cleanItem(id);
      if (c.isEmpty()) return Items.AIR;
      ResourceLocation rl = ResourceLocation.tryParse(c);
      if (rl == null) return Items.AIR;
      Item it = BuiltInRegistries.ITEM.get(rl);
      return it == Items.AIR ? Items.AIR : it;
   }

   public static boolean active(String itemId, int count) {
      return count > 0 && resolve(itemId) != Items.AIR;
   }

   public static String format(String itemId, int count) {
      Item it = resolve(itemId);
      if (it == Items.AIR || count <= 0) {
         return L.k("Бесплатно");
      }
      return count + "× " + L.s(new ItemStack(it).getHoverName());
   }

   public static int count(ServerPlayer sp, Item item) {
      if (item == Items.AIR) return 0;
      int n = 0;
      Inventory inv = sp.getInventory();
      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack s = inv.getItem(i);
         if (s.is(item)) {
            n += s.getCount();
         }
      }
      return n;
   }

   public static boolean charge(ServerPlayer sp, String itemId, int amount) {
      if (amount <= 0) return true;
      Item item = resolve(itemId);
      if (item == Items.AIR) return true;
      if (sp.getAbilities().instabuild) return true;
      if (count(sp, item) < amount) return false;
      int left = amount;
      Inventory inv = sp.getInventory();
      for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
         ItemStack s = inv.getItem(i);
         if (s.is(item)) {
            int k = Math.min(left, s.getCount());
            s.shrink(k);
            left -= k;
         }
      }
      return true;
   }

   public static void giveCurrency(ServerPlayer sp, String itemId, int amount) {
      Item item = resolve(itemId);
      if (item == Items.AIR || amount <= 0) return;
      int max = Math.max(1, item.getDefaultMaxStackSize());
      int left = amount;
      while (left > 0) {
         int k = Math.min(left, max);
         PaperService.give(sp, new ItemStack(item, k));
         left -= k;
      }
   }

   public static void deliverCurrency(net.minecraft.server.MinecraftServer server, String uuid, String itemId, int amount, String from) {
      Item item = resolve(itemId);
      if (item == Items.AIR || amount <= 0 || uuid == null || uuid.isEmpty()) return;
      int max = Math.max(1, item.getDefaultMaxStackSize());
      int left = amount;
      while (left > 0) {
         int k = Math.min(left, max);
         BureauService.deliver(server, uuid, new ItemStack(item, k), from);
         left -= k;
      }
   }

   public static void dropCurrency(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, String itemId, int amount) {
      Item item = resolve(itemId);
      if (item == Items.AIR || amount <= 0) return;
      int max = Math.max(1, item.getDefaultMaxStackSize());
      int left = amount;
      while (left > 0) {
         int k = Math.min(left, max);
         net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(item, k));
         left -= k;
      }
   }
}
