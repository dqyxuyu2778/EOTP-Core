package dev.eotp.core.packaged.machines;
import dev.eotp.core.EOTPCore;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
@EventBusSubscriber(modid=EOTPCore.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class PackagedMachinesClient {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event){event.register(PackagedMachinesContent.MENU.get(),MachineCrafterScreen::new);}
}
