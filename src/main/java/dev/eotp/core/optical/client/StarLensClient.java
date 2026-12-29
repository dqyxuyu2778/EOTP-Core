package dev.eotp.core.optical.client;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.optical.StellarLenses;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

public final class StarLensClient {
    private StarLensClient() {}
    public static void register(IEventBus bus) {
        bus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() ->
            ItemProperties.register(StellarLenses.RESULT.get(), EOTPCore.id("constellation"), (stack, world, entity, seed) -> {
                var star = StellarLenses.read(stack);
                return star == null ? 0 : star.modelKey();
            })
        ));
    }
}
