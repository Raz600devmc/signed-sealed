package ru.realdocs.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

/**
 * Compact, safe clipboard export/import codec (GZIP + Base64) for sharing Document Templates ("SSDOC1:")
 * and Newspaper layouts ("SSNEWS1:") between players and servers.
 */
public final class ClipboardCodec {
   public static final String PREFIX_DOC_TPL = "SSDOC1:";
   public static final String PREFIX_NEWS = "SSNEWS1:";
   private static final int MAX_RAW_BYTES = 160 * 1024;

   private ClipboardCodec() {
   }

   public static String encode(String prefix, CompoundTag tag) {
      try {
         ByteArrayOutputStream raw = new ByteArrayOutputStream();
         try (GZIPOutputStream gz = new GZIPOutputStream(raw);
              DataOutputStream dos = new DataOutputStream(gz)) {
            NbtIo.write(tag, dos);
         }
         return prefix + Base64.getEncoder().encodeToString(raw.toByteArray());
      } catch (Exception e) {
         return "";
      }
   }

   public static CompoundTag decode(String prefix, String text) {
      if (text == null) return null;
      String s = text.trim();
      if (!s.startsWith(prefix)) return null;
      String payload = s.substring(prefix.length()).replaceAll("\\s+", "");
      if (payload.isEmpty() || payload.length() > 260_000) return null;
      try {
         byte[] compressed = Base64.getDecoder().decode(payload);
         if (compressed.length > MAX_RAW_BYTES) return null;
         ByteArrayOutputStream decomp = new ByteArrayOutputStream();
         try (GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
            byte[] buf = new byte[4096];
            int total = 0;
            int n;
            while ((n = gz.read(buf)) > 0) {
               total += n;
               if (total > MAX_RAW_BYTES) return null;
               decomp.write(buf, 0, n);
            }
         }
         try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(decomp.toByteArray()))) {
            return NbtIo.read(dis, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
         }
      } catch (Exception e) {
         return null;
      }
   }
}
