package dev.eotp.moreplanets;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
@EventBusSubscriber(modid="moreplanets",value=Dist.CLIENT)
public final class PlanetFishingClient {
 @SubscribeEvent public static void setup(FMLClientSetupEvent event){event.enqueueWork(()->ItemProperties.register(PlanetFishing.ROD.get(),ResourceLocation.withDefaultNamespace("cast"),(stack,level,entity,seed)->{
  if(!(entity instanceof Player player)||player.fishing==null)return 0;boolean main=player.getMainHandItem()==stack,off=player.getOffhandItem()==stack;if(player.getMainHandItem().getItem() instanceof net.minecraft.world.item.FishingRodItem)off=false;return main||off?1:0;
 }));}
}
