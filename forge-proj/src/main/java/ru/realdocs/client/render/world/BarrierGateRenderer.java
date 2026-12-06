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
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import ru.realdocs.block.BarrierGateBlock;
import ru.realdocs.blockentity.BarrierGateBE;

/**
 * Realistic FAAC/CAME-inspired checkpoint boom arm renderer:
 * - Glowing ribbed beacon dome inside the pedestal's steel cage
 * - Cast-iron rotary clamping bracket + twin-bar striped counterweight drum
 * - Diagonal red/white reflective aluminum boom + black rubber underside bumper + integrated LED strip
 * - Double-sided octagonal red "STOP" checkpoint sign mounted mid-boom
 * - Articulated gravity-driven pendulum support leg with rubber foot resting on the road when closed
 */
public class BarrierGateRenderer implements BlockEntityRenderer<BarrierGateBE> {
   private static final ResourceLocation ATLAS = new ResourceLocation("signedsealed", "textures/block/barrier_gate.png");
   private static final ResourceLocation WHITE = new ResourceLocation("signedsealed", "textures/misc/white.png");

   // 4x4 atlas UV tiles (0..1 top-down, matching Minecraft texture V)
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
      // Local +Z = facing (oncoming traffic), local -X = facing.getClockWise() (boom direction)
      ps.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

      // 1. Glowing Beacon Dome inside the pedestal's protective steel wire cage (y = 1.095..1.225)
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

      // 2. Animated Boom Assembly pivoting at the rotary shaft hub (-0.34, 0.80, 0.0)
      VertexConsumer vcT = buf.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
      ps.pushPose();
      ps.translate(-0.34F, 0.80F, 0.0F);
      ps.mulPose(Axis.ZP.rotationDegrees(-deg));

      // Heavy cast-iron clamping hub & bolt flange gripping boom root
      tbox(ps, vcT, -0.14F, -0.095F, -0.088F, 0.10F, 0.095F, 0.088F, UV_DARK, light, overlay);
      tbox(ps, vcT, -0.16F, -0.075F, -0.098F, -0.03F, 0.075F, 0.098F, UV_STEEL, light, overlay);

      // Counterweight extension bars + weighted hazard-striped cast-iron cylinder behind pivot (+X)
      tbox(ps, vcT, 0.08F, 0.025F, -0.055F, 0.44F, 0.055F, 0.055F, UV_STEEL, light, overlay);
      tbox(ps, vcT, 0.08F, -0.055F, -0.055F, 0.44F, -0.025F, 0.055F, UV_STEEL, light, overlay);
      tbox(ps, vcT, 0.36F, -0.105F, -0.095F, 0.56F, 0.105F, 0.095F, UV_HAZARD, light, overlay);
      tbox(ps, vcT, 0.56F, -0.085F, -0.078F, 0.60F, 0.085F, 0.078F, UV_DARK, light, overlay);

      // Main extruded aluminum boom arm with 45-degree diagonal red/white reflective chevrons
      float boomStart = -0.14F;
      float boomEnd = -(len + 0.14F);
      float segLen = 0.65F;
      float x = boomStart;
      while (x > boomEnd) {
         float nx = Math.max(boomEnd, x - segLen);
         // Main striped aluminum beam
         tbox(ps, vcT, nx, -0.052F, -0.038F, x, 0.058F, 0.038F, UV_BOOM, light, overlay);
         // Soft black rubber protective bumper along the entire underside
         tbox(ps, vcT, nx, -0.068F, -0.034F, x, -0.052F, 0.034F, UV_RUBBER, light, overlay);
         x = nx;
      }
      // Molded rubber end cap
      tbox(ps, vcT, boomEnd - 0.065F, -0.066F, -0.044F, boomEnd, 0.064F, 0.044F, UV_RUBBER, light, overlay);

      // Double-sided octagonal "STOP" checkpoint sign mounted mid-boom!
      float stopX = (boomStart + boomEnd) * 0.5F;
      tbox(ps, vcT, stopX - 0.042F, -0.082F, -0.046F, stopX + 0.042F, 0.082F, 0.046F, UV_STEEL, light, overlay);
      Matrix4f sm = ps.last().pose();
      Matrix3f sn = ps.last().normal();
      // Front (+Z) & Back (-Z) razor-sharp 8-sided STOP sign faces (transparent corners via cutout!)
      quad(vcT, sm, sn, stopX - 0.18F, 0.18F, 0.050F, stopX - 0.18F, -0.18F, 0.050F, stopX + 0.18F, -0.18F, 0.050F, stopX + 0.18F, 0.18F, 0.050F, 0, 0, 1, 255, 255, 255, 255, UV_STOP[0], UV_STOP[1], UV_STOP[2], UV_STOP[3], light, overlay);
      quad(vcT, sm, sn, stopX + 0.18F, 0.18F, -0.050F, stopX + 0.18F, -0.18F, -0.050F, stopX - 0.18F, -0.18F, -0.050F, stopX - 0.18F, 0.18F, -0.050F, 0, 0, -1, 255, 255, 255, 255, UV_STOP[0], UV_STOP[1], UV_STOP[2], UV_STOP[3], light, overlay);

      // Articulated FAAC/CAME Pendulum Folding Support Leg near tip!
      // Hinges at boomEnd + 0.24 and counter-rotates by +deg so it hangs straight down by gravity
      // and lands squarely on y = 0.00 (road surface) when closed!
      float legX = boomEnd + 0.24F;
      // Pivot clevis bracket fixed to boom underside
      tbox(ps, vcT, legX - 0.045F, -0.095F, -0.045F, legX + 0.045F, -0.052F, 0.045F, UV_DARK, light, overlay);
      ps.pushPose();
      ps.translate(legX, -0.075F, 0.0F);
      ps.mulPose(Axis.ZP.rotationDegrees(deg));
      // Telescoping stainless support leg + yellow-black caution collar + wide rubber foot pad
      tbox(ps, vcT, -0.024F, -0.685F, -0.024F, 0.024F, 0.005F, 0.024F, UV_STEEL, light, overlay);
      tbox(ps, vcT, -0.032F, -0.52F, -0.032F, 0.032F, -0.34F, 0.032F, UV_HAZARD, light, overlay);
      tbox(ps, vcT, -0.058F, -0.725F, -0.058F, 0.058F, -0.680F, 0.058F, UV_RUBBER, light, overlay);
      ps.popPose();

      // Integrated Glowing LED Safety Strip embedded along front & back of the boom!
      VertexConsumer vcLed = buf.getBuffer(RenderType.entitySolid(WHITE));
      int ledCol = (sig == 1 || open) ? 0xFF28E864
         : (sig == 2 ? scaleRgb(0xFFFF2424, pulse) : 0xFFE62828);
      box(ps, vcLed, boomEnd + 0.04F, -0.008F, 0.038F, boomStart - 0.04F, 0.012F, 0.043F, ledCol, fullLight, overlay);
      box(ps, vcLed, boomEnd + 0.04F, -0.008F, -0.043F, boomStart - 0.04F, 0.012F, -0.038F, ledCol, fullLight, overlay);
      // Glowing tip reflector dot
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
   public int getViewDistance() {
      return 96;
   }

   private static void tbox(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float[] uv, int light, int overlay) {
      Matrix4f m = ps.last().pose();
      Matrix3f n = ps.last().normal();
      float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
      quad(vc, m, n, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, 255, 255, 255, 255, u0, v0, u1, v1, light, overlay);
      quad(vc, m, n, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, 255, 255, 255, 255, u0, v0, u1, v1, light, overlay);
      quad(vc, m, n, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1, 255, 255, 255, 255, u0, v0, u1, v1, light, overlay);
      quad(vc, m, n, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, 255, 255, 255, 255, u0, v0, u1, v1, light, overlay);
      quad(vc, m, n, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0, 255, 255, 255, 255, u0, v0, u1, v1, light, overlay);
      quad(vc, m, n, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0, 255, 255, 255, 255, u0, v0, u1, v1, light, overlay);
   }

   private static void box(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int argb, int light, int overlay) {
      Matrix4f m = ps.last().pose();
      Matrix3f n = ps.last().normal();
      int a = (argb >>> 24) & 255;
      int r = (argb >>> 16) & 255;
      int g = (argb >>> 8) & 255;
      int b = argb & 255;
      quad(vc, m, n, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, r, g, b, a, 0, 0, 1, 1, light, overlay);
      quad(vc, m, n, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, r, g, b, a, 0, 0, 1, 1, light, overlay);
      quad(vc, m, n, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1, r, g, b, a, 0, 0, 1, 1, light, overlay);
      quad(vc, m, n, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, r, g, b, a, 0, 0, 1, 1, light, overlay);
      quad(vc, m, n, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0, r, g, b, a, 0, 0, 1, 1, light, overlay);
      quad(vc, m, n, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0, r, g, b, a, 0, 0, 1, 1, light, overlay);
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
