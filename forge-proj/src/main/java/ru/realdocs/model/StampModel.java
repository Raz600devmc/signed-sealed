package ru.realdocs.model;

import java.util.ArrayList;
import java.util.List;

public final class StampModel {
   public static final int SHAPE_CIRCLE = 0;
   public static final int SHAPE_OVAL = 1;
   public static final int SHAPE_RECT = 2;
   public static final int SHAPE_IMAGE = 3;
   public static final String[] SHAPE_NAMES = new String[]{"Круглая", "Овальная", "Прямоугольная", "Только картинка"};
   public static final int KIND_SEAL = 0;
   public static final int KIND_BORDER = 1;
   public static final int KIND_VISA = 2;
   public static final String[] KIND_NAMES = new String[]{"Печать", "Погранштамп", "Виза"};
   public static final String ID_APPROVED = "__APPROVED__";
   public static final String ID_EXIT = "__EXIT__";
   public static final String ID_DENIED = "__DENIED__";
   public static final String[] PRESET_NAMES = new String[]{"Синий", "Фиолетовый", "Красный", "Чёрный", "Зелёный"};
   public static final int[] PRESET_COLORS = new int[]{2046611, 5974662, 11740702, 1710618, 1993530};
   public String id = "";
   public String ownerUuid = "";
   public String ownerName = "";
   public String org = "";
   public int shape;
   public int kind;
   public int color = PRESET_COLORS[0];
   public String top = "";
   public String bottom = "";
   public String center = "";
   public boolean hasImage;
   public boolean approved;
   public boolean everApproved;
   public String created = "";
   public final List<DesignElement> visa = new ArrayList<>();

   public boolean pending() {
      return !this.approved && !this.everApproved;
   }

   public boolean revoked() {
      return !this.approved && this.everApproved;
   }

   public StampModel copy() {
      StampModel m = new StampModel();
      m.id = this.id;
      m.ownerUuid = this.ownerUuid;
      m.ownerName = this.ownerName;
      m.org = this.org;
      m.shape = this.shape;
      m.kind = this.kind;
      m.color = this.color;
      m.top = this.top;
      m.bottom = this.bottom;
      m.center = this.center;
      m.hasImage = this.hasImage;
      m.approved = this.approved;
      m.everApproved = this.everApproved;
      m.created = this.created;

      for (DesignElement e : this.visa) {
         m.visa.add(e.copy());
      }

      return m;
   }

   public static boolean isBuiltin(String id) {
      return ID_APPROVED.equals(id) || ID_EXIT.equals(id) || ID_DENIED.equals(id);
   }

   public static StampModel builtin(String id) {
      StampModel m = new StampModel();
      m.shape = SHAPE_RECT;
      m.kind = KIND_SEAL;
      m.approved = true;
      m.everApproved = true;
      m.org = ru.realdocs.L.k("КПП · Погранконтроль");
      if (ID_DENIED.equals(id)) {
         m.id = ID_DENIED;
         m.color = 0xC62020;
         m.top = ru.realdocs.L.k("ВЪЕЗД ЗАПРЕЩЁН");
         m.center = ru.realdocs.L.k("ОТКАЗ");
         m.bottom = "ENTRY · DENIED";
      } else if (ID_EXIT.equals(id)) {
         m.id = ID_EXIT;
         m.color = 0x1F56B3;
         m.top = ru.realdocs.L.k("ВЫЕЗД ОФОРМЛЕН");
         m.center = ru.realdocs.L.k("ВЫЕЗД");
         m.bottom = "EXIT · DEPARTED";
      } else {
         m.id = ID_APPROVED;
         m.color = 0x1E8E3E;
         m.top = ru.realdocs.L.k("ВЪЕЗД РАЗРЕШЁН");
         m.center = ru.realdocs.L.k("ПРИНЯТО");
         m.bottom = "ENTRY · APPROVED";
      }
      return m;
   }

   public static StampModel resolve(java.util.Map<String, StampModel> map, String id) {
      if (isBuiltin(id)) {
         return builtin(id);
      }
      return map == null ? null : map.get(id);
   }
}
