package dev.eotp.moreplanets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.*;
@EventBusSubscriber(modid="moreplanets",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class PlanetAnimalClient {
 static ResourceLocation texture(String name){return ResourceLocation.fromNamespaceAndPath("moreplanets","textures/entity/"+name+".png");}
 @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){
 event.registerEntityRenderer(NibiruHarvest.EGG_TYPE.get(),ThrownItemRenderer::new);
 event.registerEntityRenderer(PlanetAnimals.INFECTED_COW.get(),c->new CowRenderer(c){@Override public ResourceLocation getTextureLocation(Cow e){return texture("infected_cow");}});
 event.registerEntityRenderer(PlanetAnimals.CHEESE_COW.get(),c->new CowRenderer(c){@Override public ResourceLocation getTextureLocation(Cow e){return texture("cheese_cow");}});
 event.registerEntityRenderer(PlanetAnimals.CHICKEN.get(),c->new ChickenRenderer(c){@Override public ResourceLocation getTextureLocation(Chicken e){return texture("infected_chicken");}});
 event.registerEntityRenderer(PlanetAnimals.SQUID.get(),c->new SquidRenderer<>(c,new SquidModel<>(c.bakeLayer(ModelLayers.SQUID))){@Override public ResourceLocation getTextureLocation(PlanetAnimals.InfectedSquid e){return texture("infected_squid");}});
 event.registerEntityRenderer(PlanetAnimals.SNOWMAN.get(),c->new MobRenderer<PlanetAnimals.InfectedSnowman,SnowGolemModel<PlanetAnimals.InfectedSnowman>>(c,new SnowGolemModel<>(c.bakeLayer(ModelLayers.SNOW_GOLEM)),.5F){@Override public ResourceLocation getTextureLocation(PlanetAnimals.InfectedSnowman e){return texture("infected_snowman");}});
 }
}
