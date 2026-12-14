package ru.realdocs.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import ru.realdocs.client.held.Doc3D;
import ru.realdocs.client.held.HeldTextures;
import ru.realdocs.entity.DocFrameEntity;

/**
 * 3D Wall Document Frame Renderer:
 * draws carved beveled molding (3 styles in textures/entity/doc_frame.png), brass corner accents,
 * bottom OFFICIAL nameplate, recessed velvet mat, and the crisp live-rendered framed document inside!
 */
public class DocFrameRenderer extends EntityRenderer<DocFrameEntity> {
   private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath("signedsealed", "textures/entity/doc_frame.png");

   public DocFrameRenderer(EntityRendererProvider.Context ctx) {
      super(ctx);
   }

   @Override
   public ResourceLocation getTextureLocation(DocFrameEntity e) {
      return ATLAS;
   }

   @Override
   public void render(DocFrameEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
      float fw = e.frameW();
      float fh = e.frameH();
      float hw = fw * 0.5F;
      float hh = fh * 0.5F;
      float border = fw * 0.088F;
      float depth = 0.036F;
      int style = e.style();

      // 3 horizontal bands of 84px inside 256x256 atlas
      float v0 = (style * 84.0F + 1.0F) / 256.0F;
      float v1 = (style * 84.0F + 79.0F) / 256.0F;
      float vMid = (style * 84.0F + 40.0F) / 256.0F;

      ps.pushPose();
      ps.mulPose(Axis.YP.rotationDegrees(-e.facing().toYRot()));
      // Entity sits at wall + 0.025; shift back slightly so backing rests flush against wall
      ps.translate(0.0F, 0.0F, -0.022F);

      VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
      int ov = OverlayTexture.NO_OVERLAY;

      // 1. Recessed velvet backing mat (atlas X: 192..255)
      tbox(ps, vc, -hw + border * 0.7F, -hh + border * 0.7F, 0.0F, hw - border * 0.7F, hh - border * 0.7F, 0.014F,
         194F / 256F, v0, 254F / 256F, v1, light, ov);

      // 2. Four beveled wooden/steel outer molding bars (atlas X: 0..127)
      float mu0 = 2F / 256F, mu1 = 126F / 256F;
      // Top & bottom bars
      tbox(ps, vc, -hw, hh - border, 0.0F, hw, hh, depth, mu0, v0, mu1, v1, light, ov);
      tbox(ps, vc, -hw, -hh, 0.0F, hw, -hh + border, depth, mu0, v0, mu1, v1, light, ov);
      // Left & right bars
      tbox(ps, vc, -hw, -hh + border, 0.0F, -hw + border, hh - border, depth, mu0, v0, mu1, v1, light, ov);
      tbox(ps, vc, hw - border, -hh + border, 0.0F, hw, hh - border, depth, mu0, v0, mu1, v1, light, ov);

      // 3. Four protruding brushed brass/chrome corner brackets (atlas X: 128..191, top half)
      float cu0 = 130F / 256F, cu1 = 190F / 256F;
      float cs = border * 1.18F;
      float cd = depth + 0.005F;
      tbox(ps, vc, -hw - 0.003F, hh - cs, 0.0F, -hw + cs, hh + 0.003F, cd, cu0, v0, cu1, vMid - 0.005F, light, ov);
      tbox(ps, vc, hw - cs, hh - cs, 0.0F, hw + 0.003F, hh + 0.003F, cd, cu0, v0, cu1, vMid - 0.005F, light, ov);
      tbox(ps, vc, -hw - 0.003F, -hh - 0.003F, 0.0F, -hw + cs, -hh + cs, cd, cu0, v0, cu1, vMid - 0.005F, light, ov);
      tbox(ps, vc, hw - cs, -hh - 0.003F, 0.0F, hw + 0.003F, -hh + cs, cd, cu0, v0, cu1, vMid - 0.005F, light, ov);

      // 4. Centered bottom brass/chrome "OFFICIAL" nameplate plaque (atlas X: 128..191, bottom half)
      float pw = fw * 0.24F;
      tbox(ps, vc, -pw, -hh - 0.003F, 0.004F, pw, -hh + border * 1.05F, cd + 0.003F, cu0, vMid + 0.005F, cu1, v1, light, ov);

      // 5. Crisp live-rendered document / passport / newspaper centered inside the velvet mat!
      ItemStack inside = e.item();
      if (!inside.isEmpty()) {
         Doc3D.Model m = HeldTextures.model(inside, false);
         if (m != null) {
            float availW = (fw - border * 2.55F);
            float availH = (fh - border * 2.55F);
            float sc = Math.min(availW / Math.max(0.1F, m.w), availH / Math.max(0.1F, m.h));
            ps.pushPose();
            ps.translate(0.0F, 0.0F, 0.022F);
            ps.scale(sc, sc, 0.25F);
            Doc3D.render(ps, buf, m, 0.0F, light, ov);
            ps.popPose();
         }
      }

      ps.popPose();
      super.render(e, yaw, pt, ps, buf, light);
   }

   private static void tbox(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                            float u0, float v0, float u1, float v1, int light, int ov) {
      Matrix4f m = ps.last().pose();
      PoseStack.Pose pose = ps.last();
      quad(vc, m, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, u0, v0, u1, v1, light, ov);
      quad(vc, m, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1, u0, v0, u1, v1, light, ov);
      quad(vc, m, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, u0, v0, u1, v1, light, ov);
      quad(vc, m, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, u0, v0, u1, v1, light, ov);
      quad(vc, m, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0, u0, v0, u1, v1, light, ov);
      quad(vc, m, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0, u0, v0, u1, v1, light, ov);
   }

   private static void quad(VertexConsumer vc, Matrix4f m, PoseStack.Pose pose,
                            float x0, float y0, float z0, float x1, float y1, float z1,
                            float x2, float y2, float z2, float x3, float y3, float z3,
                            float nx, float ny, float nz, float u0, float v0, float u1, float v1, int light, int ov) {
      vc.addVertex(m, x0, y0, z0).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(ov).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x1, y1, z1).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(ov).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x2, y2, z2).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(ov).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x3, y3, z3).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(ov).setLight(light).setNormal(pose, nx, ny, nz);
   }
}
