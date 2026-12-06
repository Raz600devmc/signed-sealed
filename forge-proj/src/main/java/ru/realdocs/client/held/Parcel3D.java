package ru.realdocs.client.held;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import ru.realdocs.data.Tags;
import ru.realdocs.item.ParcelItem;
import ru.realdocs.model.MailModel;

/**
 * Full 3D renderer for ParcelItem (open, sealed with dynamic wax color, and broken)
 * WITH live player-placed 16x16 perforated postage stamps rendered directly onto the 3D box!
 */
public final class Parcel3D {
   private static final ResourceLocation ATLAS = new ResourceLocation("signedsealed", "textures/item/parcel_3d.png");

   // 4x4 atlas tiles in 0..1 UV space (matching parcel_3d.png)
   private static final float[] UV_SIDE   = {0.00F, 0.00F, 0.25F, 0.25F};
   private static final float[] UV_FRONT  = {0.25F, 0.00F, 0.50F, 0.25F};
   private static final float[] UV_TOP    = {0.50F, 0.00F, 0.75F, 0.25F};
   private static final float[] UV_INNER  = {0.75F, 0.00F, 1.00F, 0.25F};
   private static final float[] UV_FLAP   = {0.00F, 0.25F, 0.25F, 0.50F};
   private static final float[] UV_TWINE  = {0.25F, 0.25F, 0.50F, 0.50F};
   private static final float[] UV_LABEL  = {0.50F, 0.25F, 0.75F, 0.50F};
   private static final float[] UV_WAX    = {0.75F, 0.25F, 1.00F, 0.50F};
   private static final float[] UV_BROKEN = {0.00F, 0.50F, 0.25F, 0.75F};
   private static final float[] UV_PAPER  = {0.25F, 0.50F, 0.50F, 0.75F};

   private Parcel3D() {
   }

   public static void render(ItemStack stack, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
      CompoundTag tag = Tags.element(stack, ParcelItem.TAG);
      int state = tag == null ? ParcelItem.OPEN : tag.getInt("State");
      int waxIdx = tag == null ? 0 : Math.max(0, Math.min(MailModel.WAX_RGB.length - 1, tag.getInt("Wax")));
      int waxCol = 0xFF000000 | MailModel.WAX_RGB[waxIdx];

      VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
      ps.pushPose();
      // 0..1 block space -> 1/16 scale matching our parcel JSON coordinates
      ps.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);

      if (state == ParcelItem.SEALED) {
         // Closed solid cardboard parcel box (2..14, 2..10, 3..13)
         boxSides(ps, vc, 2, 2, 3, 14, 10, 13, UV_FRONT, UV_SIDE, UV_TOP, UV_FRONT, 0xFFFFFFFF, light, overlay);
         // Slightly raised top flaps
         boxUniform(ps, vc, 2.05F, 10.0F, 3.05F, 13.95F, 10.35F, 12.95F, UV_TOP, 0xFFFFFFFF, light, overlay);
         // Front shipping label
         boxUniform(ps, vc, 2.8F, 4.4F, 12.95F, 6.8F, 8.0F, 13.15F, UV_LABEL, 0xFFFFFFFF, light, overlay);

         // Crossed 3D hemp twine bands
         boxUniform(ps, vc, 1.75F, 10.22F, 7.5F, 14.25F, 10.62F, 8.5F, UV_TWINE, 0xFFFFFFFF, light, overlay);
         boxUniform(ps, vc, 1.75F, 1.75F, 7.5F, 14.25F, 2.12F, 8.5F, UV_TWINE, 0xFFFFFFFF, light, overlay);
         boxUniform(ps, vc, 1.75F, 1.75F, 7.5F, 2.12F, 10.62F, 8.5F, UV_TWINE, 0xFFFFFFFF, light, overlay);
         boxUniform(ps, vc, 13.88F, 1.75F, 7.5F, 14.25F, 10.62F, 8.5F, UV_TWINE, 0xFFFFFFFF, light, overlay);

         boxUniform(ps, vc, 7.5F, 10.22F, 2.75F, 8.5F, 10.62F, 13.25F, UV_TWINE, 0xFFFFFFFF, light, overlay);
         boxUniform(ps, vc, 7.5F, 1.75F, 2.75F, 8.5F, 2.12F, 13.25F, UV_TWINE, 0xFFFFFFFF, light, overlay);
         boxUniform(ps, vc, 7.5F, 1.75F, 2.75F, 8.5F, 10.62F, 3.12F, UV_TWINE, 0xFFFFFFFF, light, overlay);
         boxUniform(ps, vc, 7.5F, 1.75F, 12.88F, 8.5F, 10.62F, 13.25F, UV_TWINE, 0xFFFFFFFF, light, overlay);

         // Dynamic-color 3D octagonal wax seal medallion on center
         boxUniform(ps, vc, 6.3F, 10.55F, 6.3F, 9.7F, 10.95F, 9.7F, UV_WAX, waxCol, light, overlay);
         boxUniform(ps, vc, 6.9F, 10.55F, 5.9F, 9.1F, 10.92F, 10.1F, UV_WAX, waxCol, light, overlay);
         boxUniform(ps, vc, 5.9F, 10.55F, 6.9F, 10.1F, 10.92F, 9.1F, UV_WAX, waxCol, light, overlay);
         boxUniform(ps, vc, 6.8F, 10.95F, 6.8F, 9.2F, 11.28F, 9.2F, UV_WAX, waxCol, light, overlay);
      } else {
         // Hollow open cardboard box (state OPEN or BROKEN)
         boxSides(ps, vc, 2, 2, 3, 14, 3, 13, UV_FRONT, UV_SIDE, UV_INNER, UV_FRONT, 0xFFFFFFFF, light, overlay);
         boxSides(ps, vc, 2, 3, 3, 14, 10, 3.8F, UV_FRONT, UV_SIDE, UV_FLAP, UV_INNER, 0xFFFFFFFF, light, overlay);
         boxSides(ps, vc, 2, 3, 12.2F, 14, 10, 13, UV_FRONT, UV_SIDE, UV_FLAP, UV_INNER, 0xFFFFFFFF, light, overlay);
         boxSides(ps, vc, 2, 3, 3.8F, 2.8F, 10, 12.2F, UV_INNER, UV_SIDE, UV_FLAP, UV_INNER, 0xFFFFFFFF, light, overlay);
         boxSides(ps, vc, 13.2F, 3, 3.8F, 14, 10, 12.2F, UV_INNER, UV_SIDE, UV_FLAP, UV_INNER, 0xFFFFFFFF, light, overlay);
         // Crumpled inner packing paper
         boxUniform(ps, vc, 3.1F, 3.0F, 4.1F, 12.9F, 5.2F, 11.9F, UV_PAPER, 0xFFFFFFFF, light, overlay);
         // Front shipping label
         boxUniform(ps, vc, 3.2F, 4.4F, 12.95F, 8.2F, 8.2F, 13.15F, UV_LABEL, 0xFFFFFFFF, light, overlay);

         float ang = state == ParcelItem.BROKEN ? 45.0F : 22.5F;
         // North & South angled flaps
         ps.pushPose();
         ps.translate(8, 10, 3.3F);
         ps.mulPose(Axis.XP.rotationDegrees(-ang));
         boxUniform(ps, vc, -5.9F, 0, -0.3F, 5.9F, 4.3F, 0.3F, UV_FLAP, 0xFFFFFFFF, light, overlay);
         if (state == ParcelItem.BROKEN) {
            boxUniform(ps, vc, -1.3F, 2.5F, -0.85F, 1.3F, 4.2F, -0.25F, UV_BROKEN, waxCol, light, overlay);
         }
         ps.popPose();

         ps.pushPose();
         ps.translate(8, 10, 12.7F);
         ps.mulPose(Axis.XP.rotationDegrees(ang));
         boxUniform(ps, vc, -5.9F, 0, -0.3F, 5.9F, 4.3F, 0.3F, UV_FLAP, 0xFFFFFFFF, light, overlay);
         if (state == ParcelItem.BROKEN) {
            boxUniform(ps, vc, -1.5F, 2.4F, 0.25F, 1.5F, 4.2F, 0.85F, UV_BROKEN, waxCol, light, overlay);
         }
         ps.popPose();

         // West & East short flaps
         ps.pushPose();
         ps.translate(2.3F, 10, 8);
         ps.mulPose(Axis.ZP.rotationDegrees(45.0F));
         boxUniform(ps, vc, -0.3F, 0, -4.2F, 0.3F, 3.2F, 4.2F, UV_FLAP, 0xFFFFFFFF, light, overlay);
         ps.popPose();

         ps.pushPose();
         ps.translate(13.7F, 10, 8);
         ps.mulPose(Axis.ZP.rotationDegrees(-30.0F));
         boxUniform(ps, vc, -0.3F, 0, -4.2F, 0.3F, 3.2F, 4.2F, UV_FLAP, 0xFFFFFFFF, light, overlay);
         ps.popPose();

         if (state == ParcelItem.BROKEN) {
            // Cut twine remnants + broken wax shard inside
            boxUniform(ps, vc, 1.7F, 1.7F, 7.52F, 14.3F, 2.08F, 8.48F, UV_TWINE, 0xFFFFFFFF, light, overlay);
            boxUniform(ps, vc, 7.52F, 1.7F, 2.7F, 8.48F, 2.08F, 13.3F, UV_TWINE, 0xFFFFFFFF, light, overlay);
            boxUniform(ps, vc, 1.7F, 1.7F, 7.52F, 2.05F, 9.2F, 8.48F, UV_TWINE, 0xFFFFFFFF, light, overlay);
            boxUniform(ps, vc, 13.95F, 1.7F, 7.52F, 14.3F, 9.6F, 8.48F, UV_TWINE, 0xFFFFFFFF, light, overlay);
            boxUniform(ps, vc, 7.52F, 1.7F, 2.7F, 8.48F, 9.3F, 3.05F, UV_TWINE, 0xFFFFFFFF, light, overlay);
            boxUniform(ps, vc, 7.52F, 1.7F, 12.95F, 8.48F, 8.9F, 13.3F, UV_TWINE, 0xFFFFFFFF, light, overlay);
            boxUniform(ps, vc, 9.2F, 5.2F, 7.4F, 10.8F, 5.65F, 9.0F, UV_BROKEN, waxCol, light, overlay);
         }
      }

      // Overlay player-placed 16x16 perforated postage stamps directly onto the 3D parcel!
      ResourceLocation stampsTex = HeldTextures.parcelStamps(stack);
      if (stampsTex != null) {
         VertexConsumer sv = buf.getBuffer(RenderType.entityTranslucent(stampsTex));
         Matrix4f m = ps.last().pose();
         Matrix3f n = ps.last().normal();
         if (state == ParcelItem.SEALED) {
            // Top lid of sealed box (flush just above top flap & twine so every placed stamp shines!)
            quad(sv, m, n, 2.1F, 10.68F, 3.1F, 2.1F, 10.68F, 12.9F, 13.9F, 10.68F, 12.9F, 13.9F, 10.68F, 3.1F,
               0, 1, 0, 255, 255, 255, 255, 0, 0, 1, 1, light, overlay);
         } else {
            // Front wall (+Z) of open/broken box so stamps are also clearly visible before sealing!
            quad(sv, m, n, 2.2F, 9.8F, 13.20F, 2.2F, 2.4F, 13.20F, 13.8F, 2.4F, 13.20F, 13.8F, 9.8F, 13.20F,
               0, 0, 1, 255, 255, 255, 255, 0, 0, 1, 1, light, overlay);
         }
      }

      ps.popPose();
   }

   private static void boxUniform(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float[] uv, int argb, int light, int overlay) {
      boxSides(ps, vc, x0, y0, z0, x1, y1, z1, uv, uv, uv, uv, argb, light, overlay);
   }

   private static void boxSides(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                                float[] uvNS, float[] uvEW, float[] uvUp, float[] uvDown, int argb, int light, int overlay) {
      Matrix4f m = ps.last().pose();
      Matrix3f n = ps.last().normal();
      int a = (argb >>> 24) & 255;
      int r = (argb >>> 16) & 255;
      int g = (argb >>> 8) & 255;
      int b = argb & 255;
      quad(vc, m, n, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, r, g, b, a, uvUp[0], uvUp[1], uvUp[2], uvUp[3], light, overlay);
      quad(vc, m, n, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, r, g, b, a, uvDown[0], uvDown[1], uvDown[2], uvDown[3], light, overlay);
      quad(vc, m, n, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1, r, g, b, a, uvNS[0], uvNS[1], uvNS[2], uvNS[3], light, overlay);
      quad(vc, m, n, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, r, g, b, a, uvNS[0], uvNS[1], uvNS[2], uvNS[3], light, overlay);
      quad(vc, m, n, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0, r, g, b, a, uvEW[0], uvEW[1], uvEW[2], uvEW[3], light, overlay);
      quad(vc, m, n, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0, r, g, b, a, uvEW[0], uvEW[1], uvEW[2], uvEW[3], light, overlay);
   }

   private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n,
                            float x0, float y0, float z0, float x1, float y1, float z1,
                            float x2, float y2, float z2, float x3, float y3, float z3,
                            float nx, float ny, float nz, int r, int g, int b, int a,
                            float u0, float v0, float u1, float v1, int light, int overlay) {
      vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
      vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(u0, v1).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
      vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
      vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(u1, v0).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
   }
}
