package dev.eotp.moreplanets;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
/** Reuse vanilla dimension rendering; Diona has no cloud layer. */
@EventBusSubscriber(modid=MorePlanets.MOD_ID, bus=EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class MorePlanetsClient {
 @SubscribeEvent public static void effects(RegisterDimensionSpecialEffectsEvent event) {
  event.register(ResourceLocation.fromNamespaceAndPath(MorePlanets.MOD_ID,"diona"),new DimensionSpecialEffects.OverworldEffects(){
   @Override public float getCloudHeight(){return Float.NaN;}
  });
 }
}
