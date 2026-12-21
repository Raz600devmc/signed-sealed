package ru.realdocs.compat;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure-Java thread-safe bridge for Checkpoint Intercom diagnostics and solo echo self-test.
 * Has ZERO Simple Voice Chat imports so commands and blocks work cleanly even when SVC is absent.
 */
public final class IntercomState {
   private static final Set<UUID> LOOPBACK_PLAYERS = ConcurrentHashMap.newKeySet();

   private static volatile boolean pluginLoaded;
   private static volatile boolean serverStarted;
   private static volatile boolean categoryRegistered;
   private static volatile long packetsProcessed;
   private static volatile String lastError = "";

   private IntercomState() {
   }

   public static void markPluginLoaded() {
      pluginLoaded = true;
   }

   public static void markServerStarted(boolean started) {
      serverStarted = started;
      if (!started) {
         categoryRegistered = false;
         LOOPBACK_PLAYERS.clear();
      }
   }

   public static void markCategoryRegistered(boolean ok) {
      categoryRegistered = ok;
   }

   public static void recordPacket() {
      packetsProcessed++;
   }

   public static void recordError(String err) {
      lastError = err == null ? "" : err;
   }

   public static boolean isPluginLoaded() {
      return pluginLoaded;
   }

   public static boolean isServerStarted() {
      return serverStarted;
   }

   public static boolean isCategoryRegistered() {
      return categoryRegistered;
   }

   public static long getPacketsProcessed() {
      return packetsProcessed;
   }

   public static String getLastError() {
      return lastError;
   }

   public static boolean toggleLoopback(UUID playerUuid) {
      if (playerUuid == null) {
         return false;
      }
      if (LOOPBACK_PLAYERS.remove(playerUuid)) {
         return false;
      }
      LOOPBACK_PLAYERS.add(playerUuid);
      return true;
   }

   public static boolean isLoopback(UUID playerUuid) {
      return playerUuid != null && LOOPBACK_PLAYERS.contains(playerUuid);
   }

   public static void clearLoopback(UUID playerUuid) {
      if (playerUuid != null) {
         LOOPBACK_PLAYERS.remove(playerUuid);
      }
   }
}
