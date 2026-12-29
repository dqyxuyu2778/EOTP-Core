package dev.eotp.moreplanets;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.mojang.blaze3d.vertex.PoseStack;
/** Original textures and emissive layers on matching native entity models. */
@EventBusSubscriber(modid=MorePlanets.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ExpansionClient {
    private static ResourceLocation texture(String name) { return ResourceLocation.fromNamespaceAndPath("moreplanets","textures/entity/"+name+".png"); }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ExpansionContent.ZOMBIE.get(),ZombieSkin::new);
        event.registerEntityRenderer(FronosPets.BEARRY.get(),ctx->new FronosPetRenderer(ctx,"bearry"));
        event.registerEntityRenderer(FronosPets.BLUEBERRY.get(),ctx->new FronosPetRenderer(ctx,"giant_blueberry"));
        event.registerEntityRenderer(FronosPets.MARSHMALLOW.get(),ctx->new FronosPetRenderer(ctx,"marshmallow"));
        event.registerEntityRenderer(ExpansionContent.SKELETON.get(),SkeletonSkin::new);
        event.registerEntityRenderer(ExpansionContent.CREEPER.get(),CreeperSkin::new);
        event.registerEntityRenderer(ExpansionContent.SLIME.get(),ctx->new SlimeRenderer(ctx) { @Override public ResourceLocation getTextureLocation(Slime entity) { return texture("cheese_slime"); } });
        event.registerEntityRenderer(ExpansionContent.SPIDER.get(),SpiderSkin::new);
        event.registerEntityRenderer(FronosFauna.JELLY.get(),ctx->new SlimeRenderer(ctx) { @Override public ResourceLocation getTextureLocation(Slime entity) { return texture("jelly_slime/"+((FronosFauna.JellySlime)entity).flavorName()); } });
        event.registerEntityRenderer(ExpansionContent.ARROW_ENTITY.get(),ctx->new PlanetArrowRenderer<>(ctx, PlanetArrowRenderer.Style.PURLONITE));
    }
    @SubscribeEvent public static void petLayers(EntityRenderersEvent.RegisterLayerDefinitions event) { FronosPetRenderer.layers(event); }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) { event.enqueueWork(()->{
        ItemProperties.register(ExpansionContent.SPACE_BOW.get(),ResourceLocation.withDefaultNamespace("pull"),(stack,level,entity,seed)->entity!=null&&entity.getUseItem()==stack?(stack.getUseDuration(entity)-entity.getUseItemRemainingTicks())/20F:0F);
        ItemProperties.register(ExpansionContent.SPACE_BOW.get(),ResourceLocation.withDefaultNamespace("pulling"),(stack,level,entity,seed)->entity!=null&&entity.isUsingItem()&&entity.getUseItem()==stack?1F:0F);
    }); }
    private static final class ZombieSkin extends ZombieRenderer {
        ZombieSkin(EntityRendererProvider.Context ctx) { super(ctx); addLayer(new EyesLayer<>(this) { @Override public RenderType renderType() { return RenderType.eyes(texture("zelius_zombie_glow")); } }); }
        @Override public ResourceLocation getTextureLocation(Zombie entity) { return texture("zelius_zombie"); }
    }
    private static final class SkeletonSkin extends SkeletonRenderer {
        SkeletonSkin(EntityRendererProvider.Context ctx) { super(ctx); addLayer(new EyesLayer<>(this) { @Override public RenderType renderType() { return RenderType.eyes(texture("zelius_skeleton_glow")); } }); }
        @Override public ResourceLocation getTextureLocation(AbstractSkeleton entity) { return texture("zelius_skeleton"); }
    }
    private static final class CreeperSkin extends CreeperRenderer {
        CreeperSkin(EntityRendererProvider.Context ctx) { super(ctx); addLayer(new EyesLayer<>(this) { @Override public RenderType renderType() { return RenderType.eyes(texture("zelius_creeper_glow")); } }); }
        @Override public ResourceLocation getTextureLocation(Creeper entity) { return texture("zelius_creeper"); }
    }
    private static final class SpiderSkin extends SpiderRenderer<PlanetMobs.InfectedSpider> {
        SpiderSkin(EntityRendererProvider.Context ctx) { super(ctx); layers.removeIf(layer->layer instanceof SpiderEyesLayer); addLayer(new EyesLayer<>(this) { @Override public RenderType renderType() { return RenderType.eyes(texture("infected_cave_spider_eyes")); } }); shadowRadius=.7F; }
        @Override public ResourceLocation getTextureLocation(PlanetMobs.InfectedSpider entity) { return texture("infected_cave_spider"); }
        @Override protected void scale(PlanetMobs.InfectedSpider entity,PoseStack pose,float partialTick) { pose.scale(.7F,.7F,.7F); }
    }
}
