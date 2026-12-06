package ru.realdocs.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.nbt.CompoundTag;

/**
 * Postage stamp design (16x16 pixel art + metadata) with 12 built-in iconic real-world stamps.
 */
public final class PostageStampModel {
   public static final int W = 16;
   public static final int H = 16;

   public static final int[] PALETTE = new int[]{
      0xFF1C1E24, 0xFF5A6270, 0xFFEDE6D6, 0xFFFFFFFF,
      0xFFB8292F, 0xFFE35D5B, 0xFFD98B2B, 0xFFE8C443,
      0xFF2E6B3E, 0xFF52A866, 0xFF1F4287, 0xFF4A89DC,
      0xFF6B3A8C, 0xFFC2438B, 0xFF7D4E2D, 0xFFC89B6E
   };

   public String id = "";
   public String name = "";
   public String country = "";
   public String value = "10¢";
   public String year = "2026";
   public String author = "";
   public int border = 0xFF1F4287;
   public int bg = 0xFFEDE6D6;
   public int[] pixels = new int[W * H];

   public PostageStampModel() {
      Arrays.fill(this.pixels, this.bg);
   }

   public PostageStampModel copy() {
      PostageStampModel m = new PostageStampModel();
      m.id = this.id;
      m.name = this.name;
      m.country = this.country;
      m.value = this.value;
      m.year = this.year;
      m.author = this.author;
      m.border = this.border;
      m.bg = this.bg;
      System.arraycopy(this.pixels, 0, m.pixels, 0, W * H);
      return m;
   }

   public CompoundTag toTag() {
      CompoundTag t = new CompoundTag();
      t.putString("Id", this.id);
      t.putString("Name", this.name);
      t.putString("Country", this.country);
      t.putString("Value", this.value);
      t.putString("Year", this.year);
      t.putString("Author", this.author);
      t.putInt("Border", this.border);
      t.putInt("Bg", this.bg);
      t.putIntArray("Px", this.pixels);
      return t;
   }

   public static PostageStampModel fromTag(CompoundTag t) {
      PostageStampModel m = new PostageStampModel();
      if (t == null) {
         return m;
      }
      m.id = t.getString("Id");
      m.name = t.getString("Name");
      m.country = t.getString("Country");
      m.value = t.getString("Value");
      m.year = t.getString("Year");
      m.author = t.getString("Author");
      m.border = t.contains("Border") ? t.getInt("Border") : 0xFF1F4287;
      m.bg = t.contains("Bg") ? t.getInt("Bg") : 0xFFEDE6D6;
      int[] px = t.getIntArray("Px");
      if (px.length == W * H) {
         System.arraycopy(px, 0, m.pixels, 0, W * H);
      } else {
         Arrays.fill(m.pixels, m.bg);
      }
      return m;
   }

   public boolean isBlank() {
      return this.name.isBlank() && this.id.isBlank();
   }

   /** A postage stamp affixed onto an envelope or parcel at normalized coordinates (0..1, 0..1). */
   public static final class Placed {
      public PostageStampModel stamp = new PostageStampModel();
      public float x = 0.82F;
      public float y = 0.14F;
      public float rot = 0.0F;

      public Placed() {
      }

      public Placed(PostageStampModel stamp, float x, float y, float rot) {
         this.stamp = stamp == null ? new PostageStampModel() : stamp.copy();
         this.x = Math.max(0.05F, Math.min(0.95F, x));
         this.y = Math.max(0.06F, Math.min(0.94F, y));
         this.rot = rot;
      }

      public CompoundTag toTag() {
         CompoundTag t = this.stamp.toTag();
         t.putFloat("X", this.x);
         t.putFloat("Y", this.y);
         t.putFloat("Rot", this.rot);
         return t;
      }

      public static Placed fromTag(CompoundTag t) {
         Placed p = new Placed();
         if (t != null) {
            p.stamp = PostageStampModel.fromTag(t);
            p.x = t.contains("X") ? Math.max(0.05F, Math.min(0.95F, t.getFloat("X"))) : 0.82F;
            p.y = t.contains("Y") ? Math.max(0.06F, Math.min(0.94F, t.getFloat("Y"))) : 0.14F;
            p.rot = t.getFloat("Rot");
         }
         return p;
      }

      public int contentHash() {
         return java.util.Objects.hash(this.stamp.name, this.stamp.value, this.stamp.border, this.stamp.bg, Arrays.hashCode(this.stamp.pixels), Math.round(this.x * 100), Math.round(this.y * 100));
      }
   }

   public static List<Placed> readPlacedList(CompoundTag container, String listKey, CompoundTag legacySingle) {
      List<Placed> out = new ArrayList<>();
      if (container != null && container.contains(listKey, 9)) {
         net.minecraft.nbt.ListTag l = container.getList(listKey, 10);
         for (int i = 0; i < l.size(); i++) {
            Placed p = Placed.fromTag(l.getCompound(i));
            if (!p.stamp.isBlank()) {
               out.add(p);
            }
         }
      }
      if (out.isEmpty() && legacySingle != null && !legacySingle.getString("Name").isBlank()) {
         out.add(new Placed(fromTag(legacySingle), 0.86F, 0.20F, 0.0F));
      }
      return out;
   }

   public static net.minecraft.nbt.ListTag writePlacedList(List<Placed> list) {
      net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
      if (list != null) {
         for (Placed p : list) {
            l.add(p.toTag());
         }
      }
      return l;
   }

   private static PostageStampModel preset(String id, String name, String country, String value, String year, int border, int bg, String[] art, int[] cols, String keys) {
      PostageStampModel m = new PostageStampModel();
      m.id = id;
      m.name = name;
      m.country = country;
      m.value = value;
      m.year = year;
      m.author = "World Post";
      m.border = border;
      m.bg = bg;
      Arrays.fill(m.pixels, bg);
      for (int y = 0; y < Math.min(H, art.length); y++) {
         String row = art[y];
         for (int x = 0; x < Math.min(W, row.length()); x++) {
            int idx = keys.indexOf(row.charAt(x));
            if (idx >= 0 && idx < cols.length) {
               m.pixels[y * W + x] = cols[idx];
            }
         }
      }
      return m;
   }

   private static List<PostageStampModel> REAL_WORLD;

   public static List<PostageStampModel> realWorldPresets() {
      if (REAL_WORLD != null) {
         return REAL_WORLD;
      }
      List<PostageStampModel> list = new ArrayList<>();

      // 1. Penny Black (1840, UK)
      list.add(preset(
         "penny_black", "Чёрный пенни", "Великобритания", "1d", "1840",
         0xFF1A1B20, 0xFF23252C,
         new String[]{
            "gggggggggggggggg",
            "g..............g",
            "g....wwwwww....g",
            "g...wwwwwwww...g",
            "g...wwwwwbbw...g",
            "g...wwwwwwww...g",
            "g....wwwwww....g",
            "g.....wwww.....g",
            "g....wwwwww....g",
            "g...wwwwwwww...g",
            "g..wwwwwwwwww..g",
            "g..wwwwwwwwww..g",
            "g..............g",
            "g..gg..gg..gg..g",
            "g..............g",
            "gggggggggggggggg"
         },
         new int[]{0xFF23252C, 0xFF7D828E, 0xFFEDE6D6, 0xFF1C1E24},
         ".gwb"
      ));

      // 2. Inverted Jenny (1918, USA) - upside-down blue biplane inside crimson frame!
      list.add(preset(
         "inverted_jenny", "Перевёрнутая Дженни", "США", "24¢", "1918",
         0xFFC22D32, 0xFFF4EEDF,
         new String[]{
            "rrrrrrrrrrrrrrrr",
            "r..............r",
            "r..bbbbbbbbbb..r",
            "r....b....b....r",
            "r...bbbbbbbb...r",
            "r....bbbbbb....r",
            "r..bbbbbbbbbb..r",
            "r......bb......r",
            "r.....bbbb.....r",
            "r....b.bb.b....r",
            "r......bb......r",
            "r.....b..b.....r",
            "r..............r",
            "r..rr......rr..r",
            "r..............r",
            "rrrrrrrrrrrrrrrr"
         },
         new int[]{0xFFF4EEDF, 0xFFC22D32, 0xFF1F4287},
         ".rb"
      ));

      // 3. Sputnik-1 (1957, USSR)
      list.add(preset(
         "sputnik", "Спутник-1", "СССР", "40 коп.", "1957",
         0xFFB8292F, 0xFF162A59,
         new String[]{
            "bbbbbbbbbbbbbbbb",
            "b..y........w..b",
            "b........r.....b",
            "b......rr......b",
            "b.....r..sss...b",
            "b....r..sssss..b",
            "b...r..sssss.w.b",
            "b...r...sss..w.b",
            "b...r..w..w....b",
            "b....rw....w...b",
            "b.....r.....w..b",
            "b......rr......b",
            "b.y......rrr...b",
            "b...........r..b",
            "b..w...........b",
            "bbbbbbbbbbbbbbbb"
         },
         new int[]{0xFF162A59, 0xFF24458C, 0xFFE34234, 0xFFDCE2EC, 0xFFE8C443, 0xFFFFFFFF},
         ".brsyw"
      ));

      // 4. Treskilling Yellow (1855, Sweden)
      list.add(preset(
         "treskilling", "Жёлтый трёхскиллинговик", "Швеция", "3 sk", "1855",
         0xFFC99B26, 0xFFF0CB4C,
         new String[]{
            "dddddddddddddddd",
            "d..............d",
            "d....dd..dd....d",
            "d...dddddddd...d",
            "d....dddddd....d",
            "d...d..bb..d...d",
            "d...d.bbbb.d...d",
            "d...d.b..b.d...d",
            "d...d.bbbb.d...d",
            "d...d..bb..d...d",
            "d....d....d....d",
            "d.....dddd.....d",
            "d..............d",
            "d..d..dddd..d..d",
            "d..............d",
            "dddddddddddddddd"
         },
         new int[]{0xFFF0CB4C, 0xFFA67916, 0xFF245299},
         ".db"
      ));

      // 5. Apollo 11 Moon Landing (1969, USA)
      list.add(preset(
         "apollo11", "Аполлон-11", "США", "10¢", "1969",
         0xFF1D3E78, 0xFF101726,
         new String[]{
            "nnnnnnnnnnnnnnnn",
            "n..c.......w...n",
            "n.ccc..........n",
            "n..c....www....n",
            "n......wyyyw...n",
            "n......wwwww...n",
            "n.....wwwwwww..n",
            "n....ww.www.ww.n",
            "n....w..www..w.n",
            "n.......w.w....n",
            "n......ww.ww...n",
            "nggggggggggggggn",
            "nggGGGGgggGGgggn",
            "nggggggggggggggn",
            "ngGGGgggggGGgggn",
            "nnnnnnnnnnnnnnnn"
         },
         new int[]{0xFF101726, 0xFF1D3E78, 0xFF4A89DC, 0xFFFFFFFF, 0xFFE8C443, 0xFF8C929E, 0xFF626875},
         ".ncwygG"
      ));

      // 6. Mt. Fuji & Sakura (Japan)
      list.add(preset(
         "fuji_sakura", "Фудзи и Сакура", "Япония", "¥50", "1964",
         0xFFC94B72, 0xFFDCEBF7,
         new String[]{
            "pppppppppppppppp",
            "p..rr.....ss...p",
            "p.rrrr...ssss..p",
            "p..rr.....ss...p",
            "p..............p",
            "p......ww......p",
            "p.....wwww.....p",
            "p....wwbbww....p",
            "p...bbbbbbbb...p",
            "p..bbbbbbbbbb..p",
            "p.bbbbbbbbbbbb.p",
            "p.ss..gggg..ss.p",
            "p.sssggggggsss.p",
            "p..gggggggggg..p",
            "p..............p",
            "pppppppppppppppp"
         },
         new int[]{0xFFDCEBF7, 0xFFC94B72, 0xFFD9383A, 0xFFF49AB8, 0xFFFFFFFF, 0xFF395B8A, 0xFF488A56},
         ".prswbg"
      ));

      // 7. Eiffel Tower (France)
      list.add(preset(
         "eiffel", "Эйфелева башня", "Франция", "1F", "1939",
         0xFF1E4388, 0xFF5D9CE6,
         new String[]{
            "bbbbbbbbbbbbbbbb",
            "b......yy......b",
            "b......yy......b",
            "b......yy......b",
            "b.....yyyy.....b",
            "b.....yyyy.....b",
            "b.....y..y.....b",
            "b....yyyyyy....b",
            "b....y.yy.y....b",
            "b...yyyyyyyy...b",
            "b...yy....yy...b",
            "b..yyy....yyy..b",
            "b..yy......yy..b",
            "b.gggggggggggg.b",
            "b..............b",
            "bbbbbbbbbbbbbbbb"
         },
         new int[]{0xFF5D9CE6, 0xFF1E4388, 0xFFE5B942, 0xFF3E8750},
         ".byg"
      ));

      // 8. Basel Dove (1845, Switzerland)
      list.add(preset(
         "basel_dove", "Базельская голубка", "Швейцария", "2½ Rp", "1845",
         0xFF1B1E26, 0xFFC22D32,
         new String[]{
            "kkkkkkkkkkkkkkkk",
            "kbbbbbbbbbbbbbbk",
            "kb............bk",
            "kb...ww.......bk",
            "kb..wwww..ww..bk",
            "kb...wwwwwww..bk",
            "kb....wwwwww..bk",
            "kb.....wwwww..bk",
            "kb....wwww....bk",
            "kb...ww..yy...bk",
            "kb.......yy...bk",
            "kb............bk",
            "kb..ww....ww..bk",
            "kb............bk",
            "kbbbbbbbbbbbbbbk",
            "kkkkkkkkkkkkkkkk"
         },
         new int[]{0xFFC22D32, 0xFF1B1E26, 0xFF28559A, 0xFFFFFFFF, 0xFFF2DF9B},
         ".kbwy"
      ));

      // 9. British Guiana 1c Magenta (1856) - World's rarest stamp!
      list.add(preset(
         "british_guiana", "Британская Гвиана", "Гвиана", "1¢", "1856",
         0xFF5E1636, 0xFFAD3168,
         new String[]{
            "dddddddddddddddd",
            "d..............d",
            "d..kkkkkkkkkk..d",
            "d..k........k..d",
            "d..k...kk...k..d",
            "d..k..kkkk..k..d",
            "d..k.kkkkkk.k..d",
            "d..k...kk...k..d",
            "d..k.kkkkkk.k..d",
            "d..k..kkkk..k..d",
            "d..k........k..d",
            "d..kkkkkkkkkk..d",
            "d..............d",
            "d....kkkkkk....d",
            "d..............d",
            "dddddddddddddddd"
         },
         new int[]{0xFFAD3168, 0xFF5E1636, 0xFF1C161A},
         ".dk"
      ));

      // 10. Germany Posthorn (1951, Germany)
      list.add(preset(
         "posthorn_de", "Почтовый рожок", "Германия", "20 Pf", "1951",
         0xFF1F5E38, 0xFF2E8552,
         new String[]{
            "dddddddddddddddd",
            "d..............d",
            "d..wwwwwwwwww..d",
            "d..w........w..d",
            "d..w...yy...w..d",
            "d..w..y..y..w..d",
            "d..w.yy..yy.w..d",
            "d..w..yyyy..w..d",
            "d..w.y....yyw..d",
            "d..w........w..d",
            "d..wwwwwwwwww..d",
            "d..............d",
            "d..yy..ww..yy..d",
            "d..............d",
            "d..............d",
            "dddddddddddddddd"
         },
         new int[]{0xFF2E8552, 0xFF1F5E38, 0xFFF3EEDF, 0xFFE8C443},
         ".dwy"
      ));

      // 11. First Russian Stamp (1857, Russia)
      list.add(preset(
         "russian_1857", "Первая русская марка", "Россия", "10 коп.", "1857",
         0xFF6B4226, 0xFF9E6B43,
         new String[]{
            "dddddddddddddddd",
            "d..............d",
            "d....bbbbbb....d",
            "d...bbbbbbbb...d",
            "d..bb..yy..bb..d",
            "d..bb.yyyy.bb..d",
            "d..bb.y..y.bb..d",
            "d..bb.yyyy.bb..d",
            "d..bb..yy..bb..d",
            "d..bb.y..y.bb..d",
            "d...bbbbbbbb...d",
            "d....bbbbbb....d",
            "d..............d",
            "d..ww..yy..ww..d",
            "d..............d",
            "dddddddddddddddd"
         },
         new int[]{0xFF9E6B43, 0xFF6B4226, 0xFF2B60A8, 0xFFE8C443, 0xFFF4EEDF},
         ".dbyw"
      ));

      // 12. International Air Mail
      list.add(preset(
         "airmail", "Авиапочта", "Международная", "AIR", "1975",
         0xFF204B96, 0xFF3A75C4,
         new String[]{
            "rrwwbbrrwwbbrrww",
            "r..............w",
            "w......ww......b",
            "b.....wwww.....b",
            "b..wwwwwwwwww..r",
            "r.wwwwwwwwwwww.r",
            "r.....wwww.....w",
            "w.....wwww.....w",
            "b....wwwwww....b",
            "b...ww....ww...b",
            "r..............r",
            "r..yyyyyyyyyy..w",
            "w..............w",
            "b..ww..ww..ww..b",
            "b..............r",
            "rrwwbbrrwwbbrrww"
         },
         new int[]{0xFF3A75C4, 0xFFD13438, 0xFFFFFFFF, 0xFF1A3A78, 0xFFE8C443},
         ".rwby"
      ));

      REAL_WORLD = List.copyOf(list);
      return REAL_WORLD;
   }

   public static PostageStampModel presetById(String id) {
      for (PostageStampModel m : realWorldPresets()) {
         if (m.id.equals(id)) {
            return m.copy();
         }
      }
      return realWorldPresets().get(0).copy();
   }
}
