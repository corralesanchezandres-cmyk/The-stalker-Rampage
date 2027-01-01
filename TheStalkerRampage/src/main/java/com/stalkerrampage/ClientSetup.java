package com.stalkerrampage;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StalkerRampage.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(StalkerRampage.STALKER.get(), Renderer::new);
    }

    static class Renderer extends HumanoidMobRenderer<StalkerEntity, HumanoidModel<StalkerEntity>> {
        private static final ResourceLocation TEXTURE =
                new ResourceLocation(StalkerRampage.ID, "textures/entity/stalker.png");

        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.6F);
        }

        @Override
        public void render(StalkerEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            model.crouching = e.isCrouching();
            super.render(e, yaw, partial, pose, buffers, light);
        }

        @Override
        protected void scale(StalkerEntity e, PoseStack pose, float partial) {
            pose.scale(1.2F, e.isCrouching() ? 1.1F : 1.4F, 1.2F);
        }

        @Override
        public ResourceLocation getTextureLocation(StalkerEntity e) {
            return TEXTURE;
        }
    }
}
