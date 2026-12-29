package dev.eotp.core.integration.creeponia;

import dev.eotp.core.EOTPCore;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT)
public final class CreeponiaRenderers {
    private CreeponiaRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        // The hole mesh and lens are drawn in the existing world-space passes.
        event.registerEntityRenderer(CreeponiaContent.BLACK_HOLE.get(), NoopRenderer::new);
        event.registerEntityRenderer(CreeponiaContent.WHITE_HOLE.get(), NoopRenderer::new);
        for (CreeponiaContent.Family family : CreeponiaContent.FAMILIES) {
            event.<PrimedTnt>registerEntityRenderer(family.primed.get(), TntRenderer::new);
            ResourceLocation skin = EOTPCore.id("textures/entity/" + family.id + "_creeper.png");
            event.registerEntityRenderer(family.creeper.get(), context -> new CreeperRenderer(context) {
                @Override
                public ResourceLocation getTextureLocation(Creeper creeper) {
                    return skin;
                }
            });
        }
    }
}
