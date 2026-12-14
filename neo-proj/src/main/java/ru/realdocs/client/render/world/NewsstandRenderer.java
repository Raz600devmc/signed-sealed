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

/** Renders large crisp live front pages of the stocked newspaper onto the 2x2 Newsstand's wide slanted rack! */
public class NewsstandRenderer implements BlockEntityRenderer<NewsstandBE> {
   public NewsstandRenderer(BlockEntityRendererProvider.Context ctx) {
   }

   @Override
   public net.minecraft.world.phys.AABB getRenderBoundingBox(NewsstandBE be) {
      return new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(2.5);
   }

   @Override
   public void render(NewsstandBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
      if (be.edition.isEmpty() || be.stock <= 0) return;
      Direction f = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
      PaperCodec.Ref ref = PaperCodec.ref(be.edition);
      ResourceLocation front = HeldTextures.paperPage(ref, 0, 768);
      int tone = 0xFF000000 | PaperModel.TONE_RGB[0];

      ps.pushPose();
      // Center of master bottom-left block
      ps.translate(0.5F, 0.0F, 0.5F);
      float rotY = switch (f) {
         case SOUTH -> 180.0F;
         case WEST -> 90.0F;
         case EAST -> -90.0F;
         default -> 0.0F;
      };
      ps.mulPose(Axis.YP.rotationDegrees(rotY));

      // On the 2x2 newsstand (X spans -15.2..+15.2 px relative to master 0..16, so center of kiosk is X = -0.5 blocks!):
      // Render TWO prominent side-by-side live front pages across the slanted rack + a right-side copy!
      Doc3D.Model m = Doc3D.Model.sheet(0.86F, 0.86F * PaperModel.H / PaperModel.W, front, null, tone);
      m.thick = 0.014F;

      // Primary large front-page copy on left/center stack (model X ≈ +4.4px -> local X = -0.225)
      ps.pushPose();
      ps.translate(-0.08F, 0.965F, -0.02F);
      ps.mulPose(Axis.YP.rotationDegrees(180.0F));
      ps.mulPose(Axis.XP.rotationDegrees(-66.0F));
      ps.scale(0.56F, 0.56F, 0.56F);
      Doc3D.render(ps, buf, m, 0.0F, light, overlay);
      ps.popPose();

      // Secondary front-page copy beside it on the right stack (model X ≈ -8.6px -> local X = -1.04)
      ps.pushPose();
      ps.translate(-0.78F, 0.965F, -0.02F);
      ps.mulPose(Axis.YP.rotationDegrees(180.0F));
      ps.mulPose(Axis.XP.rotationDegrees(-66.0F));
      ps.scale(0.56F, 0.56F, 0.56F);
      Doc3D.render(ps, buf, m, 0.0F, light, overlay);
      ps.popPose();

      ps.popPose();
   }
}
