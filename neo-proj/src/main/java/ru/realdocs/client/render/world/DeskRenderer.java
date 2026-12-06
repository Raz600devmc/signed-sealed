package ru.realdocs.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import ru.realdocs.blockentity.DeskBE;
import ru.realdocs.client.held.Doc3D;
import ru.realdocs.client.held.HeldTextures;
import ru.realdocs.client.render.MailRenderer;
import ru.realdocs.model.PaperModel;

/**
 * Renders upright 3D stamps in the desk's 4-slot brass stamp rack and stacked real documents/passports
 * lying on the inspector's desk blotter.
 */
public class DeskRenderer implements BlockEntityRenderer<DeskBE> {
   private static final float PAPER_SCALE = 0.44F;
   /** X coordinates (in local NORTH-facing desk coords centered at 0) matching the 4 brass stamp wells in inspector_desk.obj. */
   private static final float[] STAMP_X = new float[]{-0.37F, -0.23F, -0.09F, 0.05F};
   private static final float STAMP_Z = 0.305F;
   private static final float STAMP_Y = 0.948F;

   public DeskRenderer(BlockEntityRendererProvider.Context ctx) {
   }

   @Override
   public void render(DeskBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
      Direction f = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
      ps.pushPose();
      ps.translate(0.5F, 0.0F, 0.5F);
      // Note: model coordinates have +X East, +Z South (back of desk) when facing NORTH.
      // Matches ShelfRenderer transform: local -Z is front, +Z is back, +X is right (East when facing North).
      float rotY = switch (f) {
         case SOUTH -> 180.0F;
         case WEST -> 90.0F;
         case EAST -> -90.0F;
         default -> 0.0F;
      };
      ps.mulPose(Axis.YP.rotationDegrees(rotY));

      // 1) Render up to 4 upright 3D rubber stamps in the stamp rack
      for (int i = 0; i < DeskBE.STAMP_SLOTS; i++) {
         int col = be.stampColors[i];
         if (col != 0) {
            renderStamp(STAMP_X[i], STAMP_Y, STAMP_Z, col, ps, buf, light, overlay);
         }
      }

      // 1b) Built-in Papers, Please checkpoint stamps always ready on the desk: ENTRY (green), EXIT (blue) & DENIED (red)
      renderStamp(-0.39F, 0.888F, 0.02F, 0xFF1E8E3E, ps, buf, light, overlay);
      renderStamp(-0.27F, 0.888F, 0.02F, 0xFF1F56B3, ps, buf, light, overlay);
      renderStamp(-0.15F, 0.888F, 0.02F, 0xFFC62020, ps, buf, light, overlay);

      // 2) Render up to 6 stacked papers/passports/envelopes on the dark-navy desk blotter (X=+0.155, Z=-0.12)
      int[] pv = be.paperVisual;
      if (pv.length > 0) {
         float h = 0.888F;
         for (int i = 0; i < pv.length; i++) {
            int vis = pv[i];
            int kind = vis >>> 24;
            Doc3D.Model m = (i == pv.length - 1 && !be.topPaper.isEmpty()) ? HeldTextures.model(be.topPaper, false) : null;
            if (m == null) {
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
            m.thick = Math.max(m.thick, 0.022F);
            float t = m.thick * PAPER_SCALE;
            float dx = ((i * 5 + 1) % 5 - 2) * 0.010F;
            float dz = ((i * 3 + 2) % 5 - 2) * 0.008F;
            float yaw = ((i * 7 + 3) % 7 - 3) * 2.5F;

            ps.pushPose();
            ps.translate(0.155F + dx, h + t * 0.5F, -0.12F + dz);
            ps.mulPose(Axis.YP.rotationDegrees(yaw));
            ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
            ps.scale(PAPER_SCALE, PAPER_SCALE, PAPER_SCALE);
            Doc3D.render(ps, buf, m, 0.0F, light, overlay);
            ps.popPose();
            h += t + 0.002F;
         }
      }

      ps.popPose();
   }

   /** Draws a clean 3-part office rubber stamp (dark rubber base, colored ink collar, wooden knob handle). */
   private static void renderStamp(float x, float y, float z, int inkArgb, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
      // Base rubber pad
      drawBlockBox(x, y + 0.012F, z, 0.070F, 0.024F, 0.070F, 0xFF23252A, ps, buf, light, overlay);
      // Colored ink indicator collar showing stamp's real ink color
      drawBlockBox(x, y + 0.032F, z, 0.058F, 0.016F, 0.058F, inkArgb, ps, buf, light, overlay);
      // Tapered wooden neck
      drawBlockBox(x, y + 0.068F, z, 0.026F, 0.056F, 0.026F, 0xFF6B442A, ps, buf, light, overlay);
      // Rounded wooden handle knob at top
      drawBlockBox(x, y + 0.106F, z, 0.044F, 0.036F, 0.044F, 0xFF7D5032, ps, buf, light, overlay);
   }

   private static void drawBlockBox(float x, float y, float z, float w, float h, float d, int argb, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
      ps.pushPose();
      ps.translate(x, y, z);
      Doc3D.Model box = Doc3D.Model.card(null, null, argb);
      box.w = w;
      box.h = h;
      box.thick = d;
      Doc3D.render(ps, buf, box, 0.0F, light, overlay);
      ps.popPose();
   }
}
