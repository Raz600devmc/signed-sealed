package ru.realdocs.client;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

/**
 * Automatic client-side draft recovery for DocumentScreen and NewspaperEditorScreen.
 * Persists unsaved drafts into config/signedsealed_drafts/ so accidental Esc or disconnects never lose work.
 */
public final class DraftAutoSave {
   private DraftAutoSave() {
   }

   private static Path file(String key) {
      Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("signedsealed_drafts");
      return dir.resolve(key + ".nbt");
   }

   public static void save(String key, CompoundTag tag) {
      if (tag == null) return;
      try {
         Path p = file(key);
         Files.createDirectories(p.getParent());
         NbtIo.writeCompressed(tag, p);
      } catch (Exception ignored) {
      }
   }

   public static CompoundTag load(String key) {
      try {
         Path p = file(key);
         if (Files.isRegularFile(p)) {
            return NbtIo.readCompressed(p, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
         }
      } catch (Exception ignored) {
      }
      return null;
   }

   public static boolean has(String key) {
      try {
         return Files.isRegularFile(file(key));
      } catch (Exception e) {
         return false;
      }
   }

   public static void clear(String key) {
      try {
         Files.deleteIfExists(file(key));
      } catch (Exception ignored) {
      }
   }
}
