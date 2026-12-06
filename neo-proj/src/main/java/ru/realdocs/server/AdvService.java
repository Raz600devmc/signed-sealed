package ru.realdocs.server;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import ru.realdocs.Plat;
import ru.realdocs.data.OfficeData;

/**
 * Server-side advancement tracker for Signed & Sealed (NeoForge 1.21.1).
 * Persists per-player milestone counters in OfficeData and awards real Minecraft Advancements.
 */
public final class AdvService {
   private AdvService() {
   }

   public static void grant(ServerPlayer sp, String id) {
      if (sp == null || sp.server == null) return;
      AdvancementHolder root = sp.server.getAdvancements().get(Plat.rl("root"));
      if (root != null) {
         awardAll(sp, root);
      }
      AdvancementHolder adv = sp.server.getAdvancements().get(Plat.rl(id));
      if (adv != null) {
         awardAll(sp, adv);
      }
   }

   private static void awardAll(ServerPlayer sp, AdvancementHolder adv) {
      AdvancementProgress prog = sp.getAdvancements().getOrStartProgress(adv);
      if (!prog.isDone()) {
         for (String c : prog.getRemainingCriteria()) {
            sp.getAdvancements().award(adv, c);
         }
      }
   }

   private static int inc(ServerPlayer sp, String key, int delta) {
      if (sp == null || sp.server == null || delta <= 0) return 0;
      OfficeData od = OfficeData.get(sp.server);
      String u = sp.getUUID().toString();
      CompoundTag st = od.stats.computeIfAbsent(u, k -> new CompoundTag());
      int val = st.getInt(key) + delta;
      st.putInt(key, val);
      od.setDirty();
      return val;
   }

   public static void onDocIssued(ServerPlayer sp) {
      int n = inc(sp, "docs", 1);
      grant(sp, "first_doc");
      if (n >= 100) grant(sp, "bureaucrat");
   }

   public static void onPassportIssued(ServerPlayer sp) {
      inc(sp, "passports", 1);
      grant(sp, "first_passport");
   }

   public static void onForgery(ServerPlayer sp) {
      inc(sp, "forgeries", 1);
      grant(sp, "forger");
   }

   public static void onDenial(ServerPlayer sp) {
      int n = inc(sp, "denials", 1);
      if (n >= 10) grant(sp, "papers_please");
   }

   public static void onGuardPlaced(ServerPlayer sp) {
      inc(sp, "guards", 1);
      grant(sp, "border_locked");
   }

   public static void onMailSent(ServerPlayer sp, int count) {
      int n = inc(sp, "mails", Math.max(1, count));
      if (n >= 25) grant(sp, "postmaster");
   }

   public static void onParcelSent(ServerPlayer sp) {
      inc(sp, "parcels", 1);
      grant(sp, "parcel_sent");
   }

   public static void onNewspaperPublished(ServerPlayer sp) {
      int n = inc(sp, "papers", 1);
      if (n >= 10) grant(sp, "chief_editor");
   }

   public static void onScanned(ServerPlayer sp, int count) {
      int n = inc(sp, "scans", Math.max(1, count));
      if (n >= 50) grant(sp, "archivist");
   }

   public static void onStampApplied(ServerPlayer sp) {
      int n = inc(sp, "stamps", 1);
      if (n >= 25) grant(sp, "stamp_master");
   }

   public static void onAlarmTriggered(ServerPlayer sp) {
      inc(sp, "alarms", 1);
      grant(sp, "sound_alarm");
   }
}
