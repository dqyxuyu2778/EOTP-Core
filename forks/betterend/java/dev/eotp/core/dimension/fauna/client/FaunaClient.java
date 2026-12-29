package dev.eotp.core.dimension.fauna.client;
import dev.eotp.core.dimension.ForkContent;
import dev.eotp.core.dimension.fauna.Fauna;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
@EventBusSubscriber(modid="betterend",bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class FaunaClient {
    public static final ModelLayerLocation DRAGONFLY_MODEL=new ModelLayerLocation(ForkContent.id("betterend/dragonfly"),"main");
    public static final ModelLayerLocation END_SLIME_SHELL_MODEL=new ModelLayerLocation(ForkContent.id("betterend/end_slime_shell"),"main");
    public static final ModelLayerLocation END_SLIME_MODEL=new ModelLayerLocation(ForkContent.id("betterend/end_slime"),"main");
    public static final ModelLayerLocation END_FISH_MODEL=new ModelLayerLocation(ForkContent.id("betterend/end_fish"),"main");
    public static final ModelLayerLocation CUBOZOA_MODEL=new ModelLayerLocation(ForkContent.id("betterend/cubozoa"),"main");
    public static final ModelLayerLocation SILK_MOTH_MODEL=new ModelLayerLocation(ForkContent.id("betterend/silk_moth"),"main");
    public static final ModelLayerLocation NAGA_MODEL=new ModelLayerLocation(ForkContent.id("betternether/naga"),"main");
    public static final ModelLayerLocation JUNGLE_SKELETON_MODEL=new ModelLayerLocation(ForkContent.id("betternether/jungle_skeleton"),"main");
    public static final ModelLayerLocation FLYING_PIG_MODEL=new ModelLayerLocation(ForkContent.id("betternether/flying_pig"),"main");
    public static final ModelLayerLocation HYDROGEN_JELLYFISH_MODEL=new ModelLayerLocation(ForkContent.id("betternether/hydrogen_jellyfish"),"main");
    public static final ModelLayerLocation SKULL_MODEL=new ModelLayerLocation(ForkContent.id("betternether/skull"),"main");
    @SubscribeEvent public static void models(EntityRenderersEvent.RegisterLayerDefinitions e){
        e.registerLayerDefinition(DRAGONFLY_MODEL,DragonflyEntityModel::getTexturedModelData);
        e.registerLayerDefinition(END_SLIME_SHELL_MODEL,EndSlimeEntityModel::getShellOnlyTexturedModelData);
        e.registerLayerDefinition(END_SLIME_MODEL,EndSlimeEntityModel::getCompleteTexturedModelData);
        e.registerLayerDefinition(END_FISH_MODEL,EndFishEntityModel::getTexturedModelData);
        e.registerLayerDefinition(CUBOZOA_MODEL,CubozoaEntityModel::getTexturedModelData);
        e.registerLayerDefinition(SILK_MOTH_MODEL,SilkMothEntityModel::getTexturedModelData);
        e.registerLayerDefinition(NAGA_MODEL,ModelNaga::getTexturedModelData);
        e.registerLayerDefinition(JUNGLE_SKELETON_MODEL,ModelJungleSkeleton::createBodyLayer);
        e.registerLayerDefinition(FLYING_PIG_MODEL,ModelEntityFlyingPig::getTexturedModelData);
        e.registerLayerDefinition(HYDROGEN_JELLYFISH_MODEL,ModelEntityHydrogenJellyfish::getTexturedModelData);
        e.registerLayerDefinition(SKULL_MODEL,ModelSkull::getTexturedModelData);
    }
    @SubscribeEvent public static void render(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(dev.eotp.core.dimension.furniture.Seats.ENTITY.get(),dev.eotp.core.dimension.furniture.RenderChair::new);
        e.registerBlockEntityRenderer(dev.eotp.core.dimension.furniture.WoodContainers.CHEST.get(),dev.eotp.core.dimension.furniture.WoodChestRenderer::new);
        e.registerEntityRenderer(Fauna.DRAGONFLY.get(),RendererEntityDragonfly::new);
        e.registerEntityRenderer(Fauna.END_SLIME.get(),RendererEntityEndSlime::new);
        e.registerEntityRenderer(Fauna.END_FISH.get(),RendererEntityEndFish::new);
        e.registerEntityRenderer(Fauna.SHADOW_WALKER.get(),RendererEntityShadowWalker::new);
        e.registerEntityRenderer(Fauna.CUBOZOA.get(),RendererEntityCubozoa::new);
        e.registerEntityRenderer(Fauna.SILK_MOTH.get(),SilkMothEntityRenderer::new);
        e.registerEntityRenderer(Fauna.HYDROGEN_JELLYFISH.get(),RenderHydrogenJellyfish::new);
        e.registerEntityRenderer(Fauna.NAGA.get(),RenderNaga::new);
        e.registerEntityRenderer(Fauna.NAGA_PROJECTILE.get(),RenderNagaProjectile::new);
        e.registerEntityRenderer(Fauna.FLYING_PIG.get(),RenderFlyingPig::new);
        e.registerEntityRenderer(Fauna.JUNGLE_SKELETON.get(),RenderJungleSkeleton::new);
        e.registerEntityRenderer(Fauna.SKULL.get(),RenderSkull::new);
    }
}
