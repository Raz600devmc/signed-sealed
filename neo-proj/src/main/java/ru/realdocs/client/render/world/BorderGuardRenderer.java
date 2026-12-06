package ru.realdocs.client.render.world;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import ru.realdocs.Plat;
import ru.realdocs.entity.BorderGuardEntity;

/** Renders the customizable Border Guard NPC with humanoid officer model & 4 selectable uniforms. */
public class BorderGuardRenderer extends HumanoidMobRenderer<BorderGuardEntity, PlayerModel<BorderGuardEntity>> {
   private static final ResourceLocation[] SKINS = new ResourceLocation[]{
      Plat.rl("textures/entity/border_guard_0.png"),
      Plat.rl("textures/entity/border_guard_1.png"),
      Plat.rl("textures/entity/border_guard_2.png"),
      Plat.rl("textures/entity/border_guard_3.png")
   };

   public BorderGuardRenderer(EntityRendererProvider.Context ctx) {
      super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
   }

   @Override
   public ResourceLocation getTextureLocation(BorderGuardEntity entity) {
      return SKINS[entity.getSkin()];
   }
}
