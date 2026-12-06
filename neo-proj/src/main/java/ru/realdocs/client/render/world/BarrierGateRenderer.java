package ru.realdocs.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import ru.realdocs.block.BarrierGateBlock;
import ru.realdocs.blockentity.BarrierGateBE;

/**
 * Realistic FAAC/CAME-inspired checkpoint boom arm renderer (NeoForge 1.21.1).
 */
public class BarrierGateRenderer implements BlockEntityRenderer<BarrierGateBE> {
   private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath("signedsealed", "textures/block/barrier_gate.png");
   private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("signedsealed", "textures/misc/white.png");

   private static final float[] UV_DARK   = {0.258F, 0.008F, 0.492F, 0.242F};
   private static final float[] UV_STEEL  = {0.508F, 0.008F, 0.742F, 0.242F};
   private static final float[] UV_HAZARD = {0.758F, 0.008F, 0.992F, 0.242F};
   private static final float[] UV_BOOM   = {0.008F, 0.508F, 0.242F, 0.742F};
   private static final float[] UV_STOP   = {0.258F, 0.508F, 0.492F, 0.742F};
   private static final float[] UV_RUBBER = {0.508F, 0.508F, 0.742F, 0.742F};

   public BarrierGateRenderer(BlockEntityRendererProvider.Context ctx) {
   }

   @Override
   public void render(BarrierGateBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
      Direction facing = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
      int sig = be.getBlockState().getValue(BarrierGateBlock.SIGNAL);
      boolean open = be.getBlockState().getValue(BarrierGateBlock.OPEN);

      float t = be.prevAnim + (be.anim - be.prevAnim) * pt;
      float ease = t * t * (3.0F - 2.0F * t);
      float deg = ease * 84.0F;
      float len = Math.max(2, Math.min(5, be.armLength));

      long gt = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
      float pulse = 0.72F + 0.28F * Mth.sin((gt + pt) * (sig == 2 ? 0.65F : 0.16F));
      int fullLight = 0xF000F0;

      ps.pushPose();
      ps.translate(0.5F, 0.0F, 0.5F);
      ps.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

      // 1. Glowing Beacon Dome inside the pedestal's steel wire cage
      VertexConsumer vcW = buf.getBuffer(RenderType.entitySolid(WHITE));
      int domeCol;
      if (sig == 1 || open) {
         domeCol = scaleRgb(0xFF28E060, 0.85F + 0.15F * pulse);
      } else if (sig == 2) {
         domeCol = scaleRgb(0xFFFF2424, pulse);
      } else {
         domeCol = scaleRgb(0xFFF2A41E, 0.80F + 0.20F * pulse);
      }
      box(ps, vcW, -0.092F, 1.095F, -0.092F, 0.092F, 1.222F, 0.092F, domeCol, fullLight, overlay);
      box(ps, vcW, -0.068F, 1.222F, -0.068F, 0.068F, 1.242F, 0.068F, domeCol, fullLight, overlay);

      // 2. Animated Boom Assembly pivoting at rotary shaft hub (-0.34, 0.80, 0.0)
      VertexConsumer vcT = buf.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
      ps.pushPose();
      ps.translate(-0.34F, 0.80F, 0.0F);
      ps.mulPose(Axis.ZP.rotationDegrees(-deg));

      tbox(ps, vcT, -0.14F, -0.095F, -0.088F, 0.10F, 0.095F, 0.088F, UV_DARK, light, overlay);
      tbox(ps, vcT, -0.16F, -0.075F, -0.098F, -0.03F, 0.075F, 0.098F, UV_STEEL, light, overlay);

      tbox(ps, vcT, 0.08F, 0.025F, -0.055F, 0.44F, 0.055F, 0.055F, UV_STEEL, light, overlay);
      tbox(ps, vcT, 0.08F, -0.055F, -0.055F, 0.44F, -0.025F, 0.055F, UV_STEEL, light, overlay);
      tbox(ps, vcT, 0.36F, -0.105F, -0.095F, 0.56F, 0.105F, 0.095F, UV_HAZARD, light, overlay);
      tbox(ps, vcT, 0.56F, -0.085F, -0.078F, 0.60F, 0.085F, 0.078F, UV_DARK, light, overlay);

      float boomStart = -0.14F;
      float boomEnd = -(len + 0.14F);
      float segLen = 0.65F;
      float x = boomStart;
      while (x > boomEnd) {
         float nx = Math.max(boomEnd, x - segLen);
         tbox(ps, vcT, nx, -0.052F, -0.038F, x, 0.058F, 0.038F, UV_BOOM, light, overlay);
         tbox(ps, vcT, nx, -0.068F, -0.034F, x, -0.052F, 0.034F, UV_RUBBER, light, overlay);
         x = nx;
      }
      tbox(ps, vcT, boomEnd - 0.065F, -0.066F, -0.044F, boomEnd, 0.064F, 0.044F, UV_RUBBER, light, overlay);

      // Double-sided octagonal "STOP" checkpoint sign mid-boom
      float stopX = (boomStart + boomEnd) * 0.5F;
      tbox(ps, vcT, stopX - 0.042F, -0.082F, -0.046F, stopX + 0.042F, 0.082F, 0.046F, UV_STEEL, light, overlay);
      PoseStack.Pose sp = ps.last();
      Matrix4f sm = sp.pose();
      quad(vcT, sp, sm, stopX - 0.18F, 0.18F, 0.050F, stopX - 0.18F, -0.18F, 0.050F, stopX + 0.18F, -0.18F, 0.050F, stopX + 0.18F, 0.18F, 0.050F, 0, 0, 1, 255, 255, 255, 255, UV_STOP[0], UV_STOP[1], UV_STOP[2], UV_STOP[3], light, overlay);
      quad(vcT, sp, sm, stopX + 0.18F, 0.18F, -0.050F, stopX + 0.18F, -0.18F, -0.050F, stopX - 0.18F, -0.18F, -0.050F, stopX - 0.18F, 0.18F, -0.050F, 0, 0, -1, 255, 255, 255, 255, UV_STOP[0], UV_STOP[1], UV_STOP[2], UV_STOP[3], light, overlay);

      // Articulated gravity-driven pendulum support leg near tip
      float legX = boomEnd + 0.24F;
      tbox(ps, vcT, legX - 0.045F, -0.095F, -0.045F, legX + 0.045F, -0.052F, 0.045F, UV_DARK, light, overlay);
      ps.pushPose();
      ps.translate(legX, -0.075F, 0.0F);
      ps.mulPose(Axis.ZP.rotationDegrees(deg));
      tbox(ps, vcT, -0.024F, -0.685F, -0.024F, 0.024F, 0.005F, 0.024F, UV_STEEL, light, overlay);
      tbox(ps, vcT, -0.032F, -0.52F, -0.032F, 0.032F, -0.34F, 0.032F, UV_HAZARD, light, overlay);
      tbox(ps, vcT, -0.058F, -0.725F, -0.058F, 0.058F, -0.680F, 0.058F, UV_RUBBER, light, overlay);
      ps.popPose();

      // Integrated Glowing LED Safety Strip along front & back of boom
      VertexConsumer vcLed = buf.getBuffer(RenderType.entitySolid(WHITE));
      int ledCol = (sig == 1 || open) ? 0xFF28E864
         : (sig == 2 ? scaleRgb(0xFFFF2424, pulse) : 0xFFE62828);
      box(ps, vcLed, boomEnd + 0.04F, -0.008F, 0.038F, boomStart - 0.04F, 0.012F, 0.043F, ledCol, fullLight, overlay);
      box(ps, vcLed, boomEnd + 0.04F, -0.008F, -0.043F, boomStart - 0.04F, 0.012F, -0.038F, ledCol, fullLight, overlay);
      box(ps, vcLed, boomEnd - 0.072F, -0.032F, -0.032F, boomEnd - 0.062F, 0.032F, 0.032F, ledCol, fullLight, overlay);

      ps.popPose();
      ps.popPose();
   }

   private static int scaleRgb(int argb, float k) {
      int a = (argb >>> 24) & 255;
      int r = Mth.clamp((int)(((argb >>> 16) & 255) * k), 0, 255);
      int g = Mth.clamp((int)(((argb >>> 8) & 255) * k), 0, 255);
      int b = Mth.clamp((int)((argb & 255) * k), 0, 255);
      return (a << 24) | (r << 16) | (g << 8) | b;
   }

   @Override
   public boolean shouldRenderOffScreen(BarrierGateBE be) {
      return true;
   }

   @Override
   public AABB getRenderBoundingBox(BarrierGateBE be) {
      return new AABB(be.getBlockPos()).inflate(6.5);
   }

   @Override
   public int getViewDistance() {
      return 96;
   }

   private static void tbox(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float[] uv, int light, int overlay) {
      PoseStack.Pose pose = ps.last();
      Matrix4f m = pose.pose();
      float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
      quad(vc, pose, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, 255, 255, 255, 255, u0, v0, u1, v1, light, overlay);
      quad(vc, pose, m, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, 255, 255, 255, 255, u0, v0, u1, v1, light, overlay);
      quad(vc, pose, m, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1, 255, 255, 255, 255, u0, v0, u1, v1, light, overlay);
      quad(vc, pose, m, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, 255, 255, 255, 255, u0, v0, u1, v1, light, overlay);
      quad(vc, pose, m, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0, 255, 255, 255, 255, u0, v0, u1, v1, light, overlay);
      quad(vc, pose, m, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0, 255, 255, 255, 255, u0, v0, u1, v1, light, overlay);
   }

   private static void box(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int argb, int light, int overlay) {
      PoseStack.Pose pose = ps.last();
      Matrix4f m = pose.pose();
      int a = (argb >>> 24) & 255;
      int r = (argb >>> 16) & 255;
      int g = (argb >>> 8) & 255;
      int b = argb & 255;
      quad(vc, pose, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, r, g, b, a, 0, 0, 1, 1, light, overlay);
      quad(vc, pose, m, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, r, g, b, a, 0, 0, 1, 1, light, overlay);
      quad(vc, pose, m, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1, r, g, b, a, 0, 0, 1, 1, light, overlay);
      quad(vc, pose, m, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, r, g, b, a, 0, 0, 1, 1, light, overlay);
      quad(vc, pose, m, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0, r, g, b, a, 0, 0, 1, 1, light, overlay);
      quad(vc, pose, m, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0, r, g, b, a, 0, 0, 1, 1, light, overlay);
   }

   private static void quad(VertexConsumer vc, PoseStack.Pose pose, Matrix4f m,
                            float x0, float y0, float z0, float x1, float y1, float z1,
                            float x2, float y2, float z2, float x3, float y3, float z3,
                            float nx, float ny, float nz, int r, int g, int b, int a,
                            float u0, float v0, float u1, float v1, int light, int overlay) {
      vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
   }
}
