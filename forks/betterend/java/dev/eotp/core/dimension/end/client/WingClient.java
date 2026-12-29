package dev.eotp.core.dimension.end.client;

import dev.eotp.core.dimension.end.EndArmor;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ElytraItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid="betterend",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class WingClient {
    public static final ModelLayerLocation LAYER=new ModelLayerLocation(ResourceLocation.parse("betterend:betterend/armored_elytra"),"main");
    @SubscribeEvent public static void model(EntityRenderersEvent.RegisterLayerDefinitions event){
        event.registerLayerDefinition(LAYER,ArmoredElytraModel::getTexturedModelData);
    }
    @SubscribeEvent public static void predicate(FMLClientSetupEvent event){
        event.enqueueWork(()->BuiltInRegistries.ITEM.stream().filter(i->i instanceof EndArmor.Wings).forEach(i->
            ItemProperties.register(i,ResourceLocation.withDefaultNamespace("broken"),(stack,world,entity,seed)->ElytraItem.isFlyEnabled(stack)?0:1)));
    }
    @SubscribeEvent public static void layer(EntityRenderersEvent.AddLayers event){
        for(var key:event.getSkins()){
            PlayerRenderer player=event.getSkin(key);
            if(player!=null)player.addLayer(new ArmoredElytraLayer<>(player,event.getEntityModels()));
        }
        for(var type:java.util.List.of(EntityType.ARMOR_STAND,EntityType.ZOMBIE,EntityType.SKELETON,EntityType.HUSK,
                EntityType.DROWNED,EntityType.STRAY,EntityType.BOGGED,EntityType.ZOMBIFIED_PIGLIN,EntityType.PIGLIN,EntityType.PIGLIN_BRUTE))
            if(event.getRenderer(type) instanceof LivingEntityRenderer<?,?> renderer)add(renderer,event);
    }
    private static <T extends net.minecraft.world.entity.LivingEntity,M extends net.minecraft.client.model.EntityModel<T>>
    void add(LivingEntityRenderer<T,M> renderer,EntityRenderersEvent.AddLayers event){
        renderer.addLayer(new ArmoredElytraLayer<>(renderer,event.getEntityModels()));
    }
}
