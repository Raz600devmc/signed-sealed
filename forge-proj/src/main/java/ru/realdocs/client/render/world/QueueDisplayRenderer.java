package ru.realdocs.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import ru.realdocs.block.QueueDisplayBlock;
import ru.realdocs.blockentity.QueueDisplayBE;

/** Renders glowing bright red & amber LED digits onto the wall-mounted Queue Display board! */
public class QueueDisplayRenderer implements BlockEntityRenderer<QueueDisplayBE> {
   private final Font font;

   public QueueDisplayRenderer(BlockEntityRendererProvider.Context ctx) {
      this.font = ctx.getFont();
   }

   @Override
   public void render(QueueDisplayBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
      if (!(be.getBlockState().getBlock() instanceof QueueDisplayBlock)) return;
      Direction f = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);

      long gt = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
      boolean flashing = gt < be.flashUntil;
      if (flashing && ((gt / 4L) & 1L) == 1L) {
         return; // Crisp LED call blink!
      }

      String ticket = be.currentNum > 0 ? be.queueId + "-" + String.format("%02d", be.currentNum) : "---";
      String win = be.currentWin.isEmpty() ? "01" : be.currentWin;

      ps.pushPose();
      ps.translate(0.5F, 0.545F, 0.5F);
      float rotY = switch (f) {
         case SOUTH -> 180.0F;
         case WEST -> 90.0F;
         case EAST -> -90.0F;
         default -> 0.0F;
      };
      ps.mulPose(Axis.YP.rotationDegrees(rotY));
      // Front face of queue_display.obj is at Z = 12.6/16 = +0.2875 from center (0.5 -> 0.7875 -> local +0.2875 facing -Z)
      ps.translate(0.0F, -0.025F, 0.282F);
      ps.mulPose(Axis.YP.rotationDegrees(180.0F));
      float sc = 0.022F;
      ps.scale(sc, -sc, sc);

      int fullLight = 0xF000F0;
      int ticketCol = flashing ? 0xFFFFEA50 : 0xFFFF382E;
      int winCol = 0xFF38F274;

      // Left LED zone: ticket number (A-14)
      int tw = this.font.width(ticket);
      this.font.drawInBatch(ticket, -11.0F - tw * 0.5F, -4.0F, ticketCol, false, ps.last().pose(), buf, Font.DisplayMode.NORMAL, 0, fullLight);

      // Right LED zone: window number (01)
      int ww = this.font.width(win);
      this.font.drawInBatch(win, 11.5F - ww * 0.5F, -4.0F, winCol, false, ps.last().pose(), buf, Font.DisplayMode.NORMAL, 0, fullLight);

      ps.popPose();
   }
}
