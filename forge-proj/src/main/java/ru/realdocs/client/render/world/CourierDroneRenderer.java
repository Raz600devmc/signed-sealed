package ru.realdocs.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import ru.realdocs.entity.CourierDroneEntity;

/**
 * 3D animated quadcopter Courier Drone renderer:
 * metallic postal chassis, 4 diagonal arms with fast-spinning rotors, glowing status LED,
 * landing skids, and the actual 3D Envelope or Parcel hanging from the underbelly cargo clamp!
 */
public class CourierDroneRenderer extends EntityRenderer<CourierDroneEntity> {
   private static final ResourceLocation WHITE = new ResourceLocation("signedsealed", "textures/misc/white.png");

   public CourierDroneRenderer(EntityRendererProvider.Context ctx) {
      super(ctx);
      this.shadowRadius = 0.35F;
   }

   @Override
   public ResourceLocation getTextureLocation(CourierDroneEntity entity) {
      return WHITE;
   }

   @Override
   public void render(CourierDroneEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
      super.render(e, yaw, pt, ps, buf, light);
      int st = e.getDroneState();
      float time = e.tickCount + pt;
      float bob = Mth.sin(time * (st == CourierDroneEntity.STATE_IDLE ? 0.14F : 0.35F)) * 0.055F;
      float rotor = Mth.lerp(pt, e.prevRotorAngle, e.rotorAngle);
      float bodyYaw = Mth.lerp(pt, e.yRotO, e.getYRot());

      ps.pushPose();
      ps.translate(0.0F, 0.38F + bob, 0.0F);
      ps.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
      if (st == CourierDroneEntity.STATE_DELIVER) {
         ps.mulPose(Axis.XP.rotationDegrees(10.0F));
      }

      VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(WHITE));
      int overlay = OverlayTexture.NO_OVERLAY;
      int fullLight = 0xF000F0;

      // Central chassis (postal slate + yellow stripe top cap)
      box(ps, vc, -0.22F, -0.07F, -0.24F, 0.22F, 0.07F, 0.24F, 0xFF2B313B, light, overlay);
      box(ps, vc, -0.18F, 0.07F, -0.18F, 0.18F, 0.13F, 0.18F, 0xFFE5A924, light, overlay);
      // Postal blue badge on top
      box(ps, vc, -0.11F, 0.13F, -0.11F, 0.11F, 0.145F, 0.11F, 0xFF2A5CA8, light, overlay);

      // Glowing front status LED (cyan = idle, amber = launching, green = delivering/returning)
      int led = st == CourierDroneEntity.STATE_IDLE ? 0xFF38D4FF
         : (st == CourierDroneEntity.STATE_LAUNCH ? 0xFFFFB020 : 0xFF42E66B);
      box(ps, vc, -0.07F, -0.025F, 0.235F, 0.07F, 0.035F, 0.275F, led, fullLight, overlay);

      // Landing skids underneath
      box(ps, vc, -0.18F, -0.22F, -0.20F, -0.15F, -0.19F, 0.20F, 0xFF474E59, light, overlay);
      box(ps, vc, 0.15F, -0.22F, -0.20F, 0.18F, -0.19F, 0.20F, 0xFF474E59, light, overlay);
      box(ps, vc, -0.17F, -0.20F, -0.02F, -0.14F, -0.06F, 0.02F, 0xFF474E59, light, overlay);
      box(ps, vc, 0.14F, -0.20F, -0.02F, 0.17F, -0.06F, 0.02F, 0xFF474E59, light, overlay);

      // 4 diagonal arms & spinning rotors
      float[][] motors = {{-0.34F, -0.34F}, {0.34F, -0.34F}, {-0.34F, 0.34F}, {0.34F, 0.34F}};
      for (int i = 0; i < 4; i++) {
         float mx = motors[i][0];
         float mz = motors[i][1];
         // Arm strut
         ps.pushPose();
         ps.mulPose(Axis.YP.rotationDegrees(45.0F + i * 90.0F));
         box(ps, vc, -0.028F, -0.02F, 0.16F, 0.028F, 0.03F, 0.48F, 0xFF3D4450, light, overlay);
         ps.popPose();

         // Motor housing + spinning blades
         ps.pushPose();
         ps.translate(mx, 0.04F, mz);
         box(ps, vc, -0.045F, -0.03F, -0.045F, 0.045F, 0.055F, 0.045F, 0xFF20252C, light, overlay);
         // Navigation LED under each motor
         int nav = mz > 0 ? 0xFF45E86A : 0xFFFF4040;
         box(ps, vc, -0.025F, -0.045F, -0.025F, 0.025F, -0.03F, 0.025F, nav, fullLight, overlay);

         ps.translate(0.0F, 0.065F, 0.0F);
         ps.mulPose(Axis.YP.rotationDegrees((i % 2 == 0 ? 1.0F : -1.0F) * rotor));
         box(ps, vc, -0.22F, -0.008F, -0.022F, 0.22F, 0.008F, 0.022F, 0xFFD9DEE6, light, overlay);
         box(ps, vc, -0.022F, -0.008F, -0.22F, 0.022F, 0.008F, 0.22F, 0xFFAEB6C4, light, overlay);
         ps.popPose();
      }

      // Underbelly cargo clamp & actual 3D Parcel / Envelope item!
      ItemStack cargo = e.getCargo();
      if (!cargo.isEmpty()) {
         box(ps, vc, -0.05F, -0.15F, -0.05F, 0.05F, -0.06F, 0.05F, 0xFFE5A924, light, overlay);
         ps.pushPose();
         ps.translate(0.0F, -0.34F, 0.0F);
         ps.scale(0.68F, 0.68F, 0.68F);
         Minecraft.getInstance().getItemRenderer().renderStatic(cargo, ItemDisplayContext.FIXED, light, overlay, ps, buf, e.level(), e.getId());
         ps.popPose();
      }

      ps.popPose();
   }

   private static void box(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int argb, int light, int overlay) {
      Matrix4f m = ps.last().pose();
      Matrix3f n = ps.last().normal();
      int a = (argb >>> 24) & 255;
      int r = (argb >>> 16) & 255;
      int g = (argb >>> 8) & 255;
      int b = argb & 255;
      quad(vc, m, n, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, r, g, b, a, light, overlay);
      quad(vc, m, n, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, r, g, b, a, light, overlay);
      quad(vc, m, n, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1, r, g, b, a, light, overlay);
      quad(vc, m, n, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, r, g, b, a, light, overlay);
      quad(vc, m, n, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0, r, g, b, a, light, overlay);
      quad(vc, m, n, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0, r, g, b, a, light, overlay);
   }

   private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n,
                            float x0, float y0, float z0, float x1, float y1, float z1,
                            float x2, float y2, float z2, float x3, float y3, float z3,
                            float nx, float ny, float nz, int r, int g, int b, int a, int light, int overlay) {
      vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(0, 0).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
      vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(0, 1).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
      vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(1, 1).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
      vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(1, 0).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
   }
}
