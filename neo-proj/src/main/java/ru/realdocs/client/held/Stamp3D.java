package ru.realdocs.client.held;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import ru.realdocs.client.StampCache;
import ru.realdocs.client.ui.StampAnim;
import ru.realdocs.data.Tags;
import ru.realdocs.model.StampModel;

/** 3D turned-walnut & brass Rubber Stamp renderer with live slam animation (NeoForge 1.21.1). */
public final class Stamp3D {
   private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("signedsealed", "textures/misc/white.png");

   private Stamp3D() {
   }

   private static int inkColor(ItemStack stack) {
      CompoundTag t = Tags.get(stack);
      if (t != null && t.contains("StampId")) {
         StampModel m = StampCache.INSTANCE.def(t.getString("StampId"));
         if (m != null) {
            return 0xFF000000 | (m.color & 0xFFFFFF);
         }
      }
      return 0xFF20489A;
   }

   public static void render(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
      int ink = inkColor(stack);
      VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(WHITE));

      ps.pushPose();
      boolean inHand = ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
         || ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
         || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
         || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
      if (inHand) {
         float p = StampAnim.handProgress();
         if (p > 0.0F) {
            float slam;
            if (p < 0.28F) {
               float k = p / 0.28F;
               slam = k * k * k;
            } else if (p < 0.54F) {
               slam = 1.0F;
            } else {
               float k = (p - 0.54F) / 0.46F;
               slam = 1.0F - k * k;
            }
            ps.translate(0.0F, -0.26F * slam, -0.18F * slam);
            ps.mulPose(Axis.XP.rotationDegrees(32.0F * slam));
         }
      }

      ps.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);

      box(ps, vc, 3.6F, 1.0F, 4.2F, 12.4F, 2.2F, 11.8F, ink, light, overlay);
      box(ps, vc, 3.3F, 2.2F, 3.9F, 12.7F, 3.0F, 12.1F, 0xFF23262C, light, overlay);
      box(ps, vc, 3.0F, 3.0F, 3.6F, 13.0F, 5.2F, 12.4F, 0xFF6B4226, light, overlay);
      box(ps, vc, 3.6F, 5.2F, 4.2F, 12.4F, 6.0F, 11.8F, 0xFF7E4F2F, light, overlay);
      box(ps, vc, 5.6F, 3.7F, 3.45F, 10.4F, 4.6F, 3.65F, 0xFFD9B24C, light, overlay);
      box(ps, vc, 7.2F, 5.95F, 4.6F, 8.8F, 6.18F, 5.8F, ink, light, overlay);
      box(ps, vc, 6.3F, 6.0F, 6.3F, 9.7F, 7.3F, 9.7F, 0xFFD8AF49, light, overlay);
      box(ps, vc, 6.6F, 7.3F, 6.6F, 9.4F, 7.7F, 9.4F, 0xFFF0D47A, light, overlay);
      box(ps, vc, 6.9F, 7.7F, 6.9F, 9.1F, 10.8F, 9.1F, 0xFF5D3820, light, overlay);
      box(ps, vc, 5.6F, 11.4F, 5.6F, 10.4F, 14.3F, 10.4F, 0xFF7D4E2F, light, overlay);
      box(ps, vc, 6.2F, 10.8F, 6.2F, 9.8F, 14.9F, 9.8F, 0xFF8C5937, light, overlay);
      box(ps, vc, 7.2F, 14.88F, 7.2F, 8.8F, 15.15F, 8.8F, 0xFFE2BC5A, light, overlay);

      ps.popPose();
   }

   private static void box(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int argb, int light, int overlay) {
      PoseStack.Pose pose = ps.last();
      Matrix4f m = pose.pose();
      int a = (argb >>> 24) & 255;
      int r = (argb >>> 16) & 255;
      int g = (argb >>> 8) & 255;
      int b = argb & 255;
      quad(vc, pose, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, r, g, b, a, light, overlay);
      quad(vc, pose, m, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, r, g, b, a, light, overlay);
      quad(vc, pose, m, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1, r, g, b, a, light, overlay);
      quad(vc, pose, m, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, r, g, b, a, light, overlay);
      quad(vc, pose, m, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0, r, g, b, a, light, overlay);
      quad(vc, pose, m, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0, r, g, b, a, light, overlay);
   }

   private static void quad(VertexConsumer vc, PoseStack.Pose pose, Matrix4f m,
                            float x0, float y0, float z0, float x1, float y1, float z1,
                            float x2, float y2, float z2, float x3, float y3, float z3,
                            float nx, float ny, float nz, int r, int g, int b, int a, int light, int overlay) {
      vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
   }
}
