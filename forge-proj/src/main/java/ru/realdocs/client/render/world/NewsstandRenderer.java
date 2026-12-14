package ru.realdocs.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import ru.realdocs.blockentity.NewsstandBE;
import ru.realdocs.client.held.Doc3D;
import ru.realdocs.client.held.HeldTextures;
import ru.realdocs.data.PaperCodec;
import ru.realdocs.model.PaperModel;

/** Renders the live front page of the stocked newspaper onto the Newsstand's slanted display shelf! */
public class NewsstandRenderer implements BlockEntityRenderer<NewsstandBE> {
   public NewsstandRenderer(BlockEntityRendererProvider.Context ctx) {
   }

   @Override
   public void render(NewsstandBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
      if (be.edition.isEmpty() || be.stock <= 0) return;
      Direction f = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
      PaperCodec.Ref ref = PaperCodec.ref(be.edition);
      ResourceLocation front = HeldTextures.paperPage(ref, 0, 512);
      int tone = 0xFF000000 | PaperModel.TONE_RGB[0];

      ps.pushPose();
      ps.translate(0.5F, 0.565F, 0.5F);
      float rotY = switch (f) {
         case SOUTH -> 180.0F;
         case WEST -> 90.0F;
         case EAST -> -90.0F;
         default -> 0.0F;
      };
      ps.mulPose(Axis.YP.rotationDegrees(rotY));
      // Sit right atop the slanted paper stack on the newsstand tray facing NORTH (-Z)
      ps.translate(0.0F, 0.025F, -0.04F);
      ps.mulPose(Axis.YP.rotationDegrees(180.0F));
      ps.mulPose(Axis.XP.rotationDegrees(-66.0F));
      float sc = 0.42F;
      ps.scale(sc, sc, sc);
      Doc3D.Model m = Doc3D.Model.sheet(0.86F, 0.86F * PaperModel.H / PaperModel.W, front, null, tone);
      m.thick = 0.015F;
      Doc3D.render(ps, buf, m, 0.0F, light, overlay);
      ps.popPose();
   }
}
