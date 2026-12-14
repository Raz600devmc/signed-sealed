package ru.realdocs.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.joml.Matrix4f;
import ru.realdocs.L;
import ru.realdocs.block.QueueDisplayBlock;
import ru.realdocs.blockentity.QueueDisplayBE;

/**
 * Dynamic 3D Wall-Mounted LED Queue Display Renderer:
 * scales cleanly to 1x1, 2x1, 3x1, or 2x2 hall boards with crisp riveted steel casing,
 * custom header title, LED color themes, fullbright anti-clipping digits, and 3-row call history on 2x2!
 */
public class QueueDisplayRenderer implements BlockEntityRenderer<QueueDisplayBE> {
   private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath("signedsealed", "textures/block/queue_display.png");
   private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("signedsealed", "textures/misc/white.png");
   private final Font font;

   // Primary ticket color & Window number color per theme
   private static final int[] COL_TICKET = {0xFFFF382E, 0xFFFFAE24, 0xFF3CE6FF, 0xFF3BF078};
   private static final int[] COL_WIN    = {0xFF38F274, 0xFFFFE45C, 0xFFE8FAFF, 0xFFFFE252};
   private static final int[] COL_FLASH  = {0xFFFFEA50, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF};

   public QueueDisplayRenderer(BlockEntityRendererProvider.Context ctx) {
      this.font = ctx.getFont();
   }

   @Override
   public net.minecraft.world.phys.AABB getRenderBoundingBox(QueueDisplayBE be) {
      return new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(4.5);
   }

   @Override
   public void render(QueueDisplayBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
      if (!(be.getBlockState().getBlock() instanceof QueueDisplayBlock)) return;
      Direction f = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);

      int bw = Math.max(1, Math.min(3, be.boardW));
      int bh = Math.max(1, Math.min(2, be.boardH));
      int theme = Math.max(0, Math.min(3, be.ledColor));

      float margin = 0.035F;
      float xMax = 0.5F - margin;                  // Viewer's LEFT edge (+X in NORTH local)
      float xMin = 0.5F - bw + margin;             // Viewer's RIGHT edge (-X in NORTH local)
      float yMin = bh == 2 ? 0.06F : 0.14F;
      float yMax = bh == 2 ? 1.94F : 0.90F;
      float width = xMax - xMin;
      float height = yMax - yMin;
      float cx = (xMin + xMax) * 0.5F;
      float zBack = 0.45F;
      float zFront = 0.28F;
      float zWall = 0.50F;

      ps.pushPose();
      ps.translate(0.5F, 0.0F, 0.5F);
      float rotY = switch (f) {
         case SOUTH -> 180.0F;
         case WEST -> 90.0F;
         case EAST -> -90.0F;
         default -> 0.0F;
      };
      ps.mulPose(Axis.YP.rotationDegrees(rotY));

      // 1. Textured 3D riveted steel chassis + wall mounting rails + top glare visor
      VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
      // Mounting rails (steel region: 112..144, 0..32)
      tbox(ps, vc, xMin + 0.08F, yMin + height * 0.18F, zBack, xMax - 0.08F, yMin + height * 0.26F, zWall,
         114F / 256F, 2F / 256F, 142F / 256F, 30F / 256F, light, overlay);
      tbox(ps, vc, xMin + 0.08F, yMax - height * 0.26F, zBack, xMax - 0.08F, yMax - height * 0.18F, zWall,
         114F / 256F, 2F / 256F, 142F / 256F, 30F / 256F, light, overlay);
      // Main dark steel chassis (casing region: 0..64, 0..64)
      tbox(ps, vc, xMin, yMin, zFront, xMax, yMax, zBack,
         2F / 256F, 2F / 256F, 62F / 256F, 62F / 256F, light, overlay);
      // Top glare visor lip overhanging front glass
      tbox(ps, vc, xMin, yMax - 0.045F, zFront - 0.048F, xMax, yMax, zFront,
         2F / 256F, 2F / 256F, 62F / 256F, 20F / 256F, light, overlay);

      // 2. Crisp flat front faceplate: blue header bar, dark recessed dot-matrix glass, divider & power LED
      int fullLight = 0xF000F0;
      float frame = 0.045F;
      float hdrH = bh == 2 ? 0.22F : 0.155F;
      float footH = 0.065F;
      float ix0 = xMin + frame;
      float ix1 = xMax - frame;
      float iyTop = yMax - frame;
      float iyHdrBot = iyTop - hdrH;
      float iyScreenTop = iyHdrBot - 0.025F;
      float iyScreenBot = yMin + footH;
      float zFace = zFront - 0.003F;

      VertexConsumer solid = buf.getBuffer(RenderType.entitySolid(WHITE));
      // Blue header strip
      frontQuad(ps, solid, ix0, iyHdrBot, ix1, iyTop, zFace, 28, 62, 110, light, overlay);
      // Dark tinted LED glass background
      frontQuad(ps, solid, ix0, iyScreenBot, ix1, iyScreenTop, zFace, 10, 14, 19, fullLight, overlay);

      // Vertical divider between Ticket column (left 58%) and Window column (right 42%)
      // Remember: viewer LEFT is +X (ix1), viewer RIGHT is -X (ix0)
      float splitX = ix1 - (ix1 - ix0) * 0.58F;
      float mainBot = bh == 2 ? (iyScreenBot + (iyScreenTop - iyScreenBot) * 0.48F) : iyScreenBot;
      frontQuad(ps, solid, splitX - 0.008F, mainBot + 0.02F, splitX + 0.008F, iyScreenTop - 0.02F, zFace - 0.001F, 36, 46, 62, fullLight, overlay);

      // Horizontal separator for 2x2 history zone
      if (bh == 2) {
         frontQuad(ps, solid, ix0 + 0.02F, mainBot - 0.008F, ix1 - 0.02F, mainBot + 0.008F, zFace - 0.001F, 36, 46, 62, fullLight, overlay);
      }

      // Glowing green power indicator LED on bottom-left bezel
      frontQuad(ps, solid, ix1 - 0.06F, yMin + 0.018F, ix1 - 0.025F, yMin + 0.048F, zFace - 0.001F, 48, 240, 104, fullLight, overlay);

      // 3. Fullbright crisp text & LED digits (flipped 180 deg around Y so +X reads left-to-right!)
      long gt = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
      boolean flashing = gt < be.flashUntil;
      boolean blinkOff = flashing && ((gt / 4L) & 1L) == 1L;

      float innerW = ix1 - ix0;
      ps.pushPose();
      // Place origin at center of faceplate facing -Z
      ps.translate(cx, 0.0F, zFace - 0.004F);
      ps.mulPose(Axis.YP.rotationDegrees(180.0F));
      // Now local +X = viewer RIGHT, -X = viewer LEFT, +Y = UP!

      // Header labels: Left = Custom Title (or QUEUE), Right = WINDOW
      String hdrLeft = (be.title != null && !be.title.isBlank()) ? be.title : L.t("ОЧЕРЕДЬ");
      String hdrRight = L.t("ОКНО");
      float hdrScale = Math.min(hdrH * 0.62F / 9.0F, (innerW * 0.52F) / Math.max(20, this.font.width(hdrLeft)));
      drawText(ps, buf, hdrLeft, -innerW * 0.47F, iyHdrBot + hdrH * 0.5F, hdrScale, 0xFFFFDC55, false, fullLight);
      float winHdrScale = Math.min(hdrH * 0.58F / 9.0F, (innerW * 0.36F) / Math.max(16, this.font.width(hdrRight)));
      drawText(ps, buf, hdrRight, innerW * 0.29F, iyHdrBot + hdrH * 0.5F, winHdrScale, 0xFFD8E6F8, true, fullLight);

      // Active Ticket # and Window # inside the primary LED area
      if (!blinkOff) {
         String ticket = be.currentNum > 0 ? be.queueId + "-" + String.format("%02d", be.currentNum) : "---";
         String win = be.currentWin.isEmpty() ? "01" : be.currentWin;
         float mainH = iyScreenTop - mainBot;
         float mainMidY = (iyScreenTop + mainBot) * 0.5F;
         float leftW = innerW * 0.54F;
         float rightW = innerW * 0.38F;

         // Auto-fit scale so text NEVER overflows the panel!
         float tScale = Math.min(mainH * 0.64F / 9.0F, leftW / Math.max(12, this.font.width(ticket)));
         float wScale = Math.min(mainH * 0.64F / 9.0F, rightW / Math.max(10, this.font.width(win)));
         int tCol = flashing ? COL_FLASH[theme] : COL_TICKET[theme];
         int wCol = COL_WIN[theme];

         // Left zone center in flipped coords: -innerW/2 + innerW*0.29 = -innerW*0.21
         drawText(ps, buf, ticket, -innerW * 0.21F, mainMidY, tScale, tCol, true, fullLight);
         // Right zone center: -innerW/2 + innerW*0.79 = +innerW*0.29
         drawText(ps, buf, win, innerW * 0.29F, mainMidY, wScale, wCol, true, fullLight);
      }

      // On 2x2 hall boards: render up to 3 previous calls in the lower history matrix!
      if (bh == 2) {
         float histH = mainBot - iyScreenBot - 0.04F;
         float rowH = histH / 3.0F;
         float rScale = Math.min(rowH * 0.68F / 9.0F, (innerW * 0.42F) / 48.0F);
         int shown = 0;
         for (int i = 1; i < be.history.size() && shown < 3; i++) {
            String raw = be.history.get(i);
            String[] parts = raw.split("\\|", -1);
            String hTicket = parts[0];
            String hWin = parts.length > 1 ? parts[1] : "01";
            float ry = mainBot - 0.03F - (shown + 0.5F) * rowH;
            drawText(ps, buf, hTicket, -innerW * 0.21F, ry, rScale, 0xFFCC7A48, true, fullLight);
            drawText(ps, buf, "→  " + hWin, innerW * 0.27F, ry, rScale, 0xFF66B882, true, fullLight);
            shown++;
         }
         if (shown == 0) {
            drawText(ps, buf, L.t("Ожидание вызовов…"), 0.0F, (mainBot + iyScreenBot) * 0.5F, rScale * 0.85F, 0xFF425468, true, fullLight);
         }
      }

      ps.popPose();
      ps.popPose();
   }

   private void drawText(PoseStack ps, MultiBufferSource buf, String text, float x, float y, float scale, int color, boolean centered, int light) {
      if (text == null || text.isEmpty() || scale <= 0.0005F) return;
      ps.pushPose();
      ps.translate(x, y, 0.0F);
      ps.scale(scale, -scale, scale);
      float dx = centered ? -this.font.width(text) * 0.5F : 0.0F;
      this.font.drawInBatch(text, dx, -4.0F, color, false, ps.last().pose(), buf, Font.DisplayMode.NORMAL, 0, light);
      ps.popPose();
   }

   private static void frontQuad(PoseStack ps, VertexConsumer vc, float x0, float y0, float x1, float y1, float z,
                                 int r, int g, int b, int light, int ov) {
      Matrix4f m = ps.last().pose();
      PoseStack.Pose pose = ps.last();
      // Facing -Z (counter-clockwise looking from -Z toward +Z)
      vc.addVertex(m, x1, y1, z).setColor(r, g, b, 255).setUv(0, 0).setOverlay(ov).setLight(light).setNormal(pose, 0, 0, -1);
      vc.addVertex(m, x1, y0, z).setColor(r, g, b, 255).setUv(0, 1).setOverlay(ov).setLight(light).setNormal(pose, 0, 0, -1);
      vc.addVertex(m, x0, y0, z).setColor(r, g, b, 255).setUv(1, 1).setOverlay(ov).setLight(light).setNormal(pose, 0, 0, -1);
      vc.addVertex(m, x0, y1, z).setColor(r, g, b, 255).setUv(1, 0).setOverlay(ov).setLight(light).setNormal(pose, 0, 0, -1);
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
