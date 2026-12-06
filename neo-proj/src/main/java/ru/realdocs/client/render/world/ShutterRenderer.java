package ru.realdocs.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import ru.realdocs.blockentity.ArchiveBE;
import ru.realdocs.blockentity.ShutterBE;
import ru.realdocs.client.held.Doc3D;
import ru.realdocs.client.held.HeldTextures;
import ru.realdocs.client.render.MailRenderer;
import ru.realdocs.model.PaperModel;

/** Renders the document/passport/letter sitting inside the Shutter Window pass-through tray. */
public class ShutterRenderer implements BlockEntityRenderer<ShutterBE> {
   private static final float SCALE = 0.46F;

   public ShutterRenderer(BlockEntityRendererProvider.Context ctx) {
   }

   @Override
   public void render(ShutterBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
      ItemStack item = be.tray;
      if (item.isEmpty()) {
         return;
      }
      Direction f = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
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
}
