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
import org.joml.Matrix4f;
import ru.realdocs.entity.CourierDroneEntity;

/**
 * 3D animated quadcopter Courier Drone renderer backed by the 256x256 courier_drone.png atlas:
 * carbon-fiber & postal yellow-blue hull with MAIL/EXPRESS decals and cooling grilles,
 * front optical gimbal camera & glowing status LED, rear 24V LiPo battery pack,
 * 4 diagonal carbon arms with brushless copper-wound motors & yellow-tipped spinning rotors,
 * titanium landing skids, and an underbelly hazard winch + woven harness straps carrying real 3D cargo!
 */
public class CourierDroneRenderer extends EntityRenderer<CourierDroneEntity> {
   private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath("signedsealed", "textures/entity/courier_drone.png");

   // 4x4 atlas UV tiles (0..1 top-down, inset slightly to prevent mipmap bleed)
   private static final float[] UV_CARBON       = tile(0, 0);
   private static final float[] UV_CHASSIS_SIDE = tile(1, 0);
   private static final float[] UV_TOP_SHELL    = tile(2, 0);
   private static final float[] UV_BADGE_TOP    = tile(3, 0);

   private static final float[] UV_CAMERA       = tile(0, 1);
   private static final float[] UV_BATTERY      = tile(1, 1);
   private static final float[] UV_MOTOR        = tile(2, 1);
   private static final float[] UV_BLADE        = tile(3, 1);

   private static final float[] UV_SKID         = tile(0, 2);
   private static final float[] UV_CLAMP        = tile(1, 2);
   private static final float[] UV_STRAP        = tile(2, 2);
   private static final float[] UV_ARM          = tile(3, 2);

   private static final float[] UV_LED_CYAN     = tile(0, 3);
   private static final float[] UV_LED_AMBER    = tile(1, 3);
   private static final float[] UV_LED_GREEN    = tile(2, 3);
   private static final float[] UV_LED_RED      = tile(3, 3);

   private static float[] tile(int col, int row) {
      float eps = 0.004F;
      return new float[]{col * 0.25F + eps, row * 0.25F + eps, (col + 1) * 0.25F - eps, (row + 1) * 0.25F - eps};
   }

   public CourierDroneRenderer(EntityRendererProvider.Context ctx) {
      super(ctx);
      this.shadowRadius = 0.35F;
   }

   @Override
   public ResourceLocation getTextureLocation(CourierDroneEntity entity) {
      return ATLAS;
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

      VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
      int overlay = OverlayTexture.NO_OVERLAY;
      int fullLight = 0xF000F0;

      // Central carbon/gunmetal chassis with MAIL/EXPRESS sides, camera nose & rear LiPo battery
      tbox6(ps, vc, -0.22F, -0.075F, -0.24F, 0.22F, 0.075F, 0.24F,
         UV_TOP_SHELL, UV_CARBON, UV_BATTERY, UV_CAMERA, UV_CHASSIS_SIDE, UV_CHASSIS_SIDE, light, overlay);

      // Postal yellow armored top cowling + winged-envelope royal-blue badge plate
      tbox6(ps, vc, -0.18F, 0.075F, -0.18F, 0.18F, 0.140F, 0.18F,
         UV_TOP_SHELL, UV_CARBON, UV_TOP_SHELL, UV_TOP_SHELL, UV_CHASSIS_SIDE, UV_CHASSIS_SIDE, light, overlay);
      tbox6(ps, vc, -0.115F, 0.140F, -0.115F, 0.115F, 0.158F, 0.115F,
         UV_BADGE_TOP, UV_CARBON, UV_TOP_SHELL, UV_TOP_SHELL, UV_TOP_SHELL, UV_TOP_SHELL, light, overlay);

      // Protruding front optical gimbal camera pod (+Z)
      tbox6(ps, vc, -0.088F, -0.085F, 0.235F, 0.088F, 0.025F, 0.290F,
         UV_CARBON, UV_CARBON, UV_CARBON, UV_CAMERA, UV_CARBON, UV_CARBON, light, overlay);

      // Glowing front status LED brow (cyan = idle, amber = launching, green = delivering/returning)
      float[] ledUv = st == CourierDroneEntity.STATE_IDLE ? UV_LED_CYAN
         : (st == CourierDroneEntity.STATE_LAUNCH ? UV_LED_AMBER : UV_LED_GREEN);
      tbox(ps, vc, -0.082F, 0.032F, 0.232F, 0.082F, 0.078F, 0.276F, ledUv, fullLight, overlay);

      // Rear removable 24V LiPo battery pack (-Z)
      tbox6(ps, vc, -0.16F, -0.055F, -0.285F, 0.16F, 0.055F, -0.235F,
         UV_CARBON, UV_CARBON, UV_BATTERY, UV_CARBON, UV_CARBON, UV_CARBON, light, overlay);

      // Titanium landing skids & dual vertical struts underneath
      tbox(ps, vc, -0.19F, -0.225F, -0.21F, -0.155F, -0.188F, 0.21F, UV_SKID, light, overlay);
      tbox(ps, vc, 0.155F, -0.225F, -0.21F, 0.19F, -0.188F, 0.21F, UV_SKID, light, overlay);
      tbox(ps, vc, -0.185F, -0.192F, -0.12F, -0.158F, -0.070F, -0.085F, UV_SKID, light, overlay);
      tbox(ps, vc, -0.185F, -0.192F, 0.085F, -0.158F, -0.070F, 0.12F, UV_SKID, light, overlay);
      tbox(ps, vc, 0.158F, -0.192F, -0.12F, 0.185F, -0.070F, -0.085F, UV_SKID, light, overlay);
      tbox(ps, vc, 0.158F, -0.192F, 0.085F, 0.185F, -0.070F, 0.12F, UV_SKID, light, overlay);

      // 4 diagonal carbon arms, copper-wound brushless motors, nav LEDs & yellow-tipped spinning rotors
      float[][] motors = {{-0.34F, -0.34F}, {0.34F, -0.34F}, {-0.34F, 0.34F}, {0.34F, 0.34F}};
      for (int i = 0; i < 4; i++) {
         float mx = motors[i][0];
         float mz = motors[i][1];

         // Diagonal carbon arm with yellow-blue wire conduit stripe
         ps.pushPose();
         ps.mulPose(Axis.YP.rotationDegrees(45.0F + i * 90.0F));
         tbox(ps, vc, -0.030F, -0.024F, 0.155F, 0.030F, 0.028F, 0.485F, UV_ARM, light, overlay);
         ps.popPose();

         // Brushless motor housing + under-motor nav LED + spinning dual carbon/yellow-tip blades
         ps.pushPose();
         ps.translate(mx, 0.035F, mz);
         tbox6(ps, vc, -0.050F, -0.035F, -0.050F, 0.050F, 0.062F, 0.050F,
            UV_SKID, UV_CARBON, UV_MOTOR, UV_MOTOR, UV_MOTOR, UV_MOTOR, light, overlay);
         // Spinner hub cap
         tbox(ps, vc, -0.020F, 0.062F, -0.020F, 0.020F, 0.088F, 0.020F, UV_SKID, light, overlay);

         // Glowing navigation LED under each motor (green front +Z, red rear -Z)
         tbox(ps, vc, -0.028F, -0.052F, -0.028F, 0.028F, -0.035F, 0.028F,
            mz > 0 ? UV_LED_GREEN : UV_LED_RED, fullLight, overlay);

         // Spinning dual-axis yellow-tipped carbon rotor blades
         ps.translate(0.0F, 0.072F, 0.0F);
         ps.mulPose(Axis.YP.rotationDegrees((i % 2 == 0 ? 1.0F : -1.0F) * rotor));
         tbox(ps, vc, -0.225F, -0.008F, -0.024F, 0.225F, 0.008F, 0.024F, UV_BLADE, light, overlay);
         ps.mulPose(Axis.YP.rotationDegrees(90.0F));
         tbox(ps, vc, -0.225F, -0.007F, -0.024F, 0.225F, 0.009F, 0.024F, UV_BLADE, light, overlay);
         ps.popPose();
      }

      // Underbelly hazard-striped cargo winch & woven harness straps holding real 3D cargo!
      tbox(ps, vc, -0.072F, -0.145F, -0.072F, 0.072F, -0.072F, 0.072F, UV_CLAMP, light, overlay);
      ItemStack cargo = e.getCargo();
      if (!cargo.isEmpty()) {
         // Woven blue-yellow cargo slings extending down around the parcel/envelope
         tbox(ps, vc, -0.095F, -0.285F, -0.024F, -0.068F, -0.130F, 0.024F, UV_STRAP, light, overlay);
         tbox(ps, vc, 0.068F, -0.285F, -0.024F, 0.095F, -0.130F, 0.024F, UV_STRAP, light, overlay);
         tbox(ps, vc, -0.024F, -0.285F, -0.095F, 0.024F, -0.130F, -0.068F, UV_STRAP, light, overlay);
         tbox(ps, vc, -0.024F, -0.285F, 0.068F, 0.024F, -0.130F, 0.095F, UV_STRAP, light, overlay);
         ps.pushPose();
         ps.translate(0.0F, -0.34F, 0.0F);
         ps.scale(0.68F, 0.68F, 0.68F);
         Minecraft.getInstance().getItemRenderer().renderStatic(cargo, ItemDisplayContext.FIXED, light, overlay, ps, buf, e.level(), e.getId());
         ps.popPose();
      } else {
         // Compact folded cargo hooks when empty
         tbox(ps, vc, -0.088F, -0.175F, -0.024F, -0.064F, -0.125F, 0.024F, UV_STRAP, light, overlay);
         tbox(ps, vc, 0.064F, -0.175F, -0.024F, 0.088F, -0.125F, 0.024F, UV_STRAP, light, overlay);
      }

      ps.popPose();
   }

   private static void tbox(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                            float[] uv, int light, int overlay) {
      tbox6(ps, vc, x0, y0, z0, x1, y1, z1, uv, uv, uv, uv, uv, uv, light, overlay);
   }

   private static void tbox6(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                             float[] up, float[] down, float[] north, float[] south, float[] west, float[] east,
                             int light, int overlay) {
      PoseStack.Pose pose = ps.last();
      Matrix4f m = pose.pose();
      quad(vc, pose, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, up, light, overlay);
      quad(vc, pose, m, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, down, light, overlay);
      quad(vc, pose, m, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1, north, light, overlay);
      quad(vc, pose, m, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, south, light, overlay);
      quad(vc, pose, m, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0, west, light, overlay);
      quad(vc, pose, m, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0, east, light, overlay);
   }

   private static void quad(VertexConsumer vc, PoseStack.Pose pose, Matrix4f m,
                            float x0, float y0, float z0, float x1, float y1, float z1,
                            float x2, float y2, float z2, float x3, float y3, float z3,
                            float nx, float ny, float nz, float[] uv, int light, int overlay) {
      float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
      vc.addVertex(m, x0, y0, z0).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x1, y1, z1).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x2, y2, z2).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x3, y3, z3).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
   }
}
