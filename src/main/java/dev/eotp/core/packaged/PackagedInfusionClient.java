package dev.eotp.core.packaged;
import dev.eotp.core.EOTPCore;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
@EventBusSubscriber(modid=EOTPCore.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class PackagedInfusionClient {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event){event.register(PackagedInfusionContent.MENU.get(),InfusionCrafterScreen::new);}
}
