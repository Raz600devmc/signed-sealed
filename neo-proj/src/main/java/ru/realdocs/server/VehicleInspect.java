package ru.realdocs.server;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import ru.realdocs.L;
import ru.realdocs.item.DocumentItem;
import ru.realdocs.item.PassportItem;

/**
 * Universal inspection helper for vanilla mounts/vehicles AND modded vehicles (NeoForge 1.21.1).
 */
public final class VehicleInspect {
   private VehicleInspect() {
   }

   public record Info(boolean mounted, Entity vehicle, String vehicleName, int passengers) {
   }

   public static Info describe(ServerPlayer sp) {
      Entity v = sp.getVehicle();
      if (v == null) {
         return new Info(false, null, "", 1);
      }
      Entity root = sp.getRootVehicle();
      Entity primary = root != null ? root : v;
      String name = L.s(primary.getDisplayName());
      if (name == null || name.isBlank()) {
         ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(primary.getType());
         name = id == null ? L.k("Транспорт") : id.getPath();
      }
      int count = 0;
      for (Entity e : primary.getSelfAndPassengers().toList()) {
         if (e instanceof ServerPlayer) {
            count++;
         }
      }
      return new Info(true, primary, name, Math.max(1, count));
   }

   public static ItemStack findDocument(ServerPlayer sp, boolean allowInventorySearch) {
      ItemStack main = sp.getMainHandItem();
      if (isInspectable(main)) {
         return main;
      }
      ItemStack off = sp.getOffhandItem();
      if (isInspectable(off)) {
         return off;
      }
      if (!allowInventorySearch) {
         return ItemStack.EMPTY;
      }
      Inventory inv = sp.getInventory();
      for (int i = 0; i < 36; i++) {
         ItemStack s = inv.getItem(i);
         if (isInspectable(s)) {
            return s;
         }
      }
      return ItemStack.EMPTY;
   }

   public static boolean isInspectable(ItemStack s) {
      return !s.isEmpty() && (s.getItem() instanceof PassportItem || s.getItem() instanceof DocumentItem);
   }

   public static String findContraband(ServerPlayer driver, String csvKeywords) {
      List<String> keys = parseKeywords(csvKeywords);
      if (keys.isEmpty()) {
         return null;
      }
      String hit = scanPlayer(driver, keys);
      if (hit != null) {
         return hit;
      }
      Entity root = driver.getRootVehicle();
      if (root != null && root != driver) {
         for (Entity e : root.getSelfAndPassengers().toList()) {
            if (e == driver) {
               continue;
            }
            if (e instanceof ServerPlayer passenger) {
               String pHit = scanPlayer(passenger, keys);
               if (pHit != null) {
                  return pHit + " (" + passenger.getGameProfile().getName() + ")";
               }
            }
            String vHit = scanVehicleCargo(e, keys);
            if (vHit != null) {
               return vHit + " (" + L.k("багажник") + ")";
            }
         }
      }
      return null;
   }

   private static String scanPlayer(ServerPlayer sp, List<String> keys) {
      Inventory inv = sp.getInventory();
      for (int i = 0; i < inv.getContainerSize(); i++) {
         String hit = matchItem(inv.getItem(i), keys);
         if (hit != null) {
            return hit;
         }
      }
      return null;
   }

   private static String scanVehicleCargo(Entity e, List<String> keys) {
      if (e instanceof ContainerEntity ce) {
         for (int i = 0; i < ce.getContainerSize(); i++) {
            String hit = matchItem(ce.getItem(i), keys);
            if (hit != null) {
               return hit;
            }
         }
      }
      if (e instanceof Container c) {
         for (int i = 0; i < c.getContainerSize(); i++) {
            String hit = matchItem(c.getItem(i), keys);
            if (hit != null) {
               return hit;
            }
         }
      }
      IItemHandler handler = e.getCapability(Capabilities.ItemHandler.ENTITY);
      if (handler != null) {
         int slots = Math.min(handler.getSlots(), 256);
         for (int i = 0; i < slots; i++) {
            String hit = matchItem(handler.getStackInSlot(i), keys);
            if (hit != null) {
               return hit;
            }
         }
      }
      if (e instanceof AbstractHorse h) {
         for (ItemStack armor : h.getArmorSlots()) {
            String hit = matchItem(armor, keys);
            if (hit != null) {
               return hit;
            }
         }
      }
      return null;
   }

   private static String matchItem(ItemStack stack, List<String> keys) {
      if (stack == null || stack.isEmpty()) {
         return null;
      }
      ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
      String idStr = id == null ? "" : id.toString().toLowerCase(Locale.ROOT);
      String nameStr = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
      for (String k : keys) {
         if (idStr.contains(k) || nameStr.contains(k)) {
            return L.s(stack.getHoverName());
         }
      }
      return null;
   }

   private static List<String> parseKeywords(String csv) {
      List<String> out = new ArrayList<>();
      if (csv == null || csv.isBlank()) {
         return out;
      }
      for (String part : csv.split("[,;\\n]")) {
         String s = part.trim().toLowerCase(Locale.ROOT);
         if (s.length() >= 2) {
            out.add(s);
         }
      }
      return out;
   }
}
