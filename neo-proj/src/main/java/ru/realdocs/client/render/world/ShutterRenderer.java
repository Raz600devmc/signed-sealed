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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.joml.Matrix4f;
import ru.realdocs.block.ShutterWindowBlock;
import ru.realdocs.blockentity.ArchiveBE;
import ru.realdocs.blockentity.ShutterBE;
import ru.realdocs.client.held.Doc3D;
import ru.realdocs.client.held.HeldTextures;
import ru.realdocs.client.render.MailRenderer;
import ru.realdocs.model.PaperModel;

/** Renders the pass-through tray document AND the glowing checkpoint intercom status LED. */
public class ShutterRenderer implements BlockEntityRenderer<ShutterBE> {
   private static final float SCALE = 0.46F;
   private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("signedsealed", "textures/misc/white.png");

   public ShutterRenderer(BlockEntityRendererProvider.Context ctx) {
   }

   @Override
   public void render(ShutterBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
      Direction f = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
      boolean open = be.getBlockState().getValue(ShutterWindowBlock.OPEN);

      // 1. Live glowing Intercom Status LED on BOTH faces of the right-hand intercom pillar
      if (be.intercom || !open) {
         long gt = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
         float pulse = 0.78F + 0.22F * Mth.sin((gt + pt) * 0.25F);
         int col = be.intercom
            ? (0xFF000000 | (Mth.clamp((int)(40 * pulse), 0, 255) << 16) | (Mth.clamp((int)(245 * pulse), 0, 255) << 8) | Mth.clamp((int)(96 * pulse), 0, 255))
            : 0xFFD03030;
         int r = (col >>> 16) & 255;
         int g = (col >>> 8) & 255;
         int b = col & 255;
         int full = 0xF000F0;

         ps.pushPose();
         ps.translate(0.5F, 0.0F, 0.5F);
         float rotY = switch (f) {
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            case EAST -> -90.0F;
            default -> 0.0F;
         };
         ps.mulPose(Axis.YP.rotationDegrees(rotY));
         VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(WHITE));
         // Right intercom pillar in NORTH local coords centered at 0: x in [-0.50 .. -0.375], z in [-0.219 .. +0.219]
         float lx = be.intercom ? -0.462F : -0.418F;
         float ly = 0.405F;
         float sz = 0.017F;
         // Front (-Z) LED
         ledQuad(ps, vc, lx - sz, ly + sz, -0.222F, lx + sz, ly - sz, -0.222F, 0, 0, -1, r, g, b, full, overlay);
         // Back (+Z) LED
         ledQuad(ps, vc, lx + sz, ly + sz, 0.222F, lx - sz, ly - sz, 0.222F, 0, 0, 1, r, g, b, full, overlay);
         ps.popPose();
      }

      // 2. Document / passport / letter sitting inside the pass-through tray
      ItemStack item = be.tray;
      if (item.isEmpty()) {
         return;
      }
      Doc3D.Model m = HeldTextures.model(item, false);
      if (m == null) {
         int vis = ArchiveBE.visualOf(item);
         int kind = vis >>> 24;
         int col = 0xFF000000 | (vis & 0xFFFFFF);
         if (kind == 1 || kind == 3) {
            m = Doc3D.Model.card(null, null, col);
         } else if (kind == 4) {
            m = Doc3D.Model.sheet(0.62F, 0.62F * PaperModel.H / PaperModel.W, null, null, col);
         } else if (kind == 5) {
            m = Doc3D.Model.sheet(0.62F, 0.62F * MailRenderer.EH / MailRenderer.EW, null, null, col);
         } else {
            m = Doc3D.Model.sheet(0.62F, 0.877F, null, null, col);
         }
      }
      m.thick = Math.max(m.thick, 0.025F);

      ps.pushPose();
      ps.translate(0.5F, 0.155F + m.thick * SCALE * 0.5F, 0.5F);
      ps.mulPose(Axis.YP.rotationDegrees(180.0F - f.toYRot()));
      ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
      ps.mulPose(Axis.ZP.rotationDegrees(180.0F));
      ps.scale(SCALE, SCALE, SCALE);
      Doc3D.render(ps, buf, m, 0.0F, light, overlay);
      ps.popPose();
   }

   private static void ledQuad(PoseStack ps, VertexConsumer vc, float x0, float y0, float z, float x1, float y1, float z2,
                               float nx, float ny, float nz, int r, int g, int b, int light, int overlay) {
      Matrix4f m = ps.last().pose();
      PoseStack.Pose pose = ps.last();
      vc.addVertex(m, x0, y0, z).setColor(r, g, b, 255).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x0, y1, z).setColor(r, g, b, 255).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x1, y1, z2).setColor(r, g, b, 255).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      vc.addVertex(m, x1, y0, z2).setColor(r, g, b, 255).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
   }
}
