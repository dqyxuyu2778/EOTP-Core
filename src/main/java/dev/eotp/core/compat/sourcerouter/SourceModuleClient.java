package dev.eotp.core.compat.sourcerouter;

import me.desht.modularrouters.core.ModDataComponents;
import me.desht.modularrouters.logic.compiled.CompiledDistributorModule.DistributorSettings;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

final class SourceModuleClient {
    static void register(IEventBus bus) {
        bus.addListener((RegisterColorHandlersEvent.Item event) -> event.register(
                (stack, layer) -> layer == 1 ? 0xffae68e4 : -1, SourceModules.LINK.get(), SourceModules.DISTRIBUTOR.get()));
        bus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() ->
                ItemProperties.register(SourceModules.DISTRIBUTOR.get(), ResourceLocation.fromNamespaceAndPath("modularrouters", "mode"),
                        (stack, world, entity, seed) -> stack.getOrDefault(ModDataComponents.DISTRIBUTOR_SETTINGS,
                                DistributorSettings.DEFAULT).isPulling() ? 1F : 0F)));
    }
    private SourceModuleClient() {}
}
