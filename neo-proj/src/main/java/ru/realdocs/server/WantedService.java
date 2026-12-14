package ru.realdocs.server;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import ru.realdocs.L;
import ru.realdocs.Perms;
import ru.realdocs.data.DocStore;
import ru.realdocs.data.OfficeData;

/**
 * 3.0.0 Republic Intelligence & Law Enforcement backend for OfficeOS 98:
 * - Wanted / Blacklist Registry (auto-enforced by Barrier Gates, Border Guards, and ID Readers!)
 * - Citizen Dossier (unified profile: wanted status, orgs, registry documents, timestamped officer notes)
 * - Checkpoint Wire / Teletype Dispatch (live broadcast bulletins across all computers & online officers)
 */
public final class WantedService {
   private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("dd.MM HH:mm");

   private WantedService() {
   }

   private static boolean canEditLaw(ServerPlayer sp) {
      return Perms.has(sp, Perms.ADMIN) || Perms.has(sp, Perms.PASSPORT_ISSUE) || Perms.has(sp, Perms.ISSUE) || sp.hasPermissions(2);
   }

   public static void handle(ServerPlayer sp, String action, CompoundTag t) {
      OfficeData od = OfficeData.get(sp.server);
      switch (action) {
         case "wanted_list":
            sendWanted(sp, od);
            break;
         case "wanted_add": {
            if (!canEditLaw(sp)) {
               DocService.err(sp, L.k("Нет прав на внесение в базу розыска."));
               return;
            }
            String name = DocService.clean(t.getString("Name"), 32, false);
            String reason = DocService.clean(t.getString("Reason"), 100, false);
            if (name.isBlank() || reason.isBlank()) {
               DocService.err(sp, L.k("Укажите имя гражданина и причину розыска."));
               return;
            }
            String fineItem = FeeUtil.cleanItem(t.getString("FineItem"));
            int fineCnt = Math.max(0, Math.min(256, t.getInt("FineCnt")));
            OfficeData.WantedEntry w = new OfficeData.WantedEntry();
            w.name = name;
            w.reason = reason;
            w.officer = sp.getGameProfile().getName();
            w.date = LocalDateTime.now().format(TS);
            w.fineItem = fineCnt > 0 ? fineItem : "";
            w.fineCount = fineCnt;
            od.wanted.put(OfficeData.key(name), w);
            od.setDirty();
            DocService.ok(sp, L.k("Гражданин внесён в базу розыска КПП: ") + name);
            broadcastWire(sp, od, L.k("РОЗЫСК: ") + name + " — " + reason
               + (fineCnt > 0 ? " (" + L.k("штраф ") + FeeUtil.format(w.fineItem, fineCnt) + ")" : ""), true);
            sendWanted(sp, od);
            break;
         }
         case "wanted_remove": {
            if (!canEditLaw(sp)) {
               DocService.err(sp, L.k("Нет прав на снятие с розыска."));
               return;
            }
            String name = t.getString("Name");
            if (od.wanted.remove(OfficeData.key(name)) != null) {
               od.setDirty();
               DocService.ok(sp, L.k("Снят с розыска: ") + name);
            }
            sendWanted(sp, od);
            break;
         }
         case "dossier_lookup": {
            sendDossier(sp, od, DocService.clean(t.getString("Query"), 32, false));
            break;
         }
         case "dossier_note": {
            String target = DocService.clean(t.getString("Target"), 32, false);
            String note = DocService.clean(t.getString("Note"), 120, false);
            if (target.isBlank() || note.isBlank()) return;
            String line = LocalDateTime.now().format(TS) + " [" + sp.getGameProfile().getName() + "] " + note;
            List<String> list = od.dossierNotes.computeIfAbsent(OfficeData.key(target), k -> new ArrayList<>());
            list.add(line);
            while (list.size() > 24) list.remove(0);
            od.setDirty();
            DocService.ok(sp, L.k("Заметка добавлена в досье: ") + target);
            sendDossier(sp, od, target);
            break;
         }
         case "wire_list":
            sendWire(sp, od);
            break;
         case "wire_post": {
            String msg = DocService.clean(t.getString("Msg"), 140, false);
            boolean urgent = t.getBoolean("Urgent") && canEditLaw(sp);
            if (msg.isBlank()) return;
            broadcastWire(sp, od, msg, urgent);
            sendWire(sp, od);
            break;
         }
      }
   }

   private static void broadcastWire(ServerPlayer author, OfficeData od, String msg, boolean urgent) {
      CompoundTag post = new CompoundTag();
      post.putString("Time", LocalDateTime.now().format(TS));
      post.putString("From", author.getGameProfile().getName());
      post.putString("Msg", msg);
      post.putBoolean("Urgent", urgent);
      od.wirePosts.add(post);
      while (od.wirePosts.size() > 40) od.wirePosts.remove(0);
      od.setDirty();

      if (urgent) {
         for (ServerPlayer p : author.server.getPlayerList().getPlayers()) {
            if (canEditLaw(p) || p == author) {
               p.sendSystemMessage(
                  L.c("⚡ " + L.k("[ТЕЛЕТАЙП КПП] ")).withStyle(ChatFormatting.RED)
                     .append(L.c(msg + " (" + author.getGameProfile().getName() + ")").withStyle(ChatFormatting.YELLOW))
               );
            }
         }
      }
   }

   public static void sendWanted(ServerPlayer sp, OfficeData od) {
      CompoundTag out = new CompoundTag();
      out.putBoolean("CanEdit", canEditLaw(sp));
      ListTag l = new ListTag();
      for (OfficeData.WantedEntry w : od.wanted.values()) {
         CompoundTag wt = w.write();
         wt.putString("FineText", FeeUtil.active(w.fineItem, w.fineCount) ? FeeUtil.format(w.fineItem, w.fineCount) : "");
         l.add(wt);
      }
      out.put("List", l);
      BureauService.send(sp, "wanted_data", out);
   }

   public static void sendWire(ServerPlayer sp, OfficeData od) {
      CompoundTag out = new CompoundTag();
      out.putBoolean("CanUrgent", canEditLaw(sp));
      ListTag l = new ListTag();
      for (int i = od.wirePosts.size() - 1; i >= 0; i--) {
         l.add(od.wirePosts.get(i).copy());
      }
      out.put("Posts", l);
      BureauService.send(sp, "wire_data", out);
   }

   public static void sendDossier(ServerPlayer sp, OfficeData od, String query) {
      CompoundTag out = new CompoundTag();
      out.putString("Target", query);
      if (query.isBlank()) {
         BureauService.send(sp, "dossier_data", out);
         return;
      }
      String[] found = BureauService.findPlayer(sp.server, query);
      String name = found != null ? found[1] : query;
      String uuid = found != null ? found[0] : "";
      out.putString("Target", name);
      out.putBoolean("Known", found != null);
      out.putBoolean("Online", !uuid.isEmpty() && BureauService.online(sp.server, uuid) != null);

      OfficeData.WantedEntry w = od.wantedOf(name);
      if (w != null) {
         out.putBoolean("Wanted", true);
         out.putString("WantedReason", w.reason);
         out.putString("WantedBy", w.officer + " · " + w.date);
         if (FeeUtil.active(w.fineItem, w.fineCount)) {
            out.putString("WantedFine", FeeUtil.format(w.fineItem, w.fineCount));
         }
      }

      // Organizations this citizen belongs to
      ListTag orgs = new ListTag();
      if (!uuid.isEmpty()) {
         for (OfficeData.Org o : od.orgs.values()) {
            if (o.isMember(uuid)) {
               String role = o.isOwner(uuid) ? L.k("глава") : (o.isManager(uuid) ? L.k("руководитель") : L.k("участник"));
               orgs.add(StringTag.valueOf(o.name + " (" + role + ")"));
            }
         }
      }
      out.put("Orgs", orgs);

      // Registry documents mentioning this citizen
      ListTag docs = new ListTag();
      String ql = name.toLowerCase(java.util.Locale.ROOT);
      DocStore store = DocStore.get(sp.server);
      for (Map.Entry<String, CompoundTag> e : od.regDocs.entrySet()) {
         CompoundTag dt = e.getValue();
         String holder = dt.getString("Holder");
         String author = dt.getString("Author");
         if (holder.toLowerCase(java.util.Locale.ROOT).contains(ql) || author.toLowerCase(java.util.Locale.ROOT).contains(ql)) {
            String reg = e.getKey();
            String docId = od.regs.getOrDefault(reg, "");
            DocStore.Rec rec = store.docs.get(docId);
            String st = (rec != null && rec.revoked) ? " [АННУЛ.]" : "";
            docs.add(StringTag.valueOf(reg + " · " + dt.getString("Subject") + st));
            if (docs.size() >= 12) break;
         }
      }
      out.put("Docs", docs);

      ListTag notes = new ListTag();
      List<String> nl = od.dossierNotes.get(OfficeData.key(name));
      if (nl != null) {
         for (int i = nl.size() - 1; i >= 0; i--) notes.add(StringTag.valueOf(nl.get(i)));
      }
      out.put("Notes", notes);
      BureauService.send(sp, "dossier_data", out);
   }
}
