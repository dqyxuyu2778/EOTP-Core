package dev.eotp.core.compat.sourcerouter;

import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import dev.eotp.core.EOTPCore;
import me.desht.modularrouters.core.ModBlockEntities;
import me.desht.modularrouters.core.ModCreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

public final class SourceModules {
    public static final DeferredItem<SourceModule> LINK =
            EOTPCore.ITEMS.register("source_module", SourceModule::new);
    public static final DeferredItem<SourceModule.Distributor> DISTRIBUTOR =
            EOTPCore.ITEMS.register("source_distributor_module", SourceModule.Distributor::new);

    // BufferHandler watches capabilities it was asked for, and invalidates the router when
    // the backing item's capability changes. A constant marker avoids churn as the jar fills.
    static final ItemCapability<Boolean, Void> SINGLE_JAR =
            ItemCapability.createVoid(EOTPCore.id("single_source_jar"), Boolean.class);

    public static void register(IEventBus bus) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT)
            SourceModuleClient.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerItem(SINGLE_JAR, (stack, unused) -> stack.getCount()==1 ? Boolean.TRUE : null,
                    BlockRegistry.SOURCE_JAR.get().asItem());
            event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, ModBlockEntities.MODULAR_ROUTER.get(),
                    (router, side) -> JarBuffer.available(router) ? new JarBuffer(router) : null);
        });
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTab() == ModCreativeModeTabs.DEFAULT.get()) {
                event.accept(LINK.get());
                event.accept(DISTRIBUTOR.get());
            }
        });
    }
    private SourceModules() {}
}
