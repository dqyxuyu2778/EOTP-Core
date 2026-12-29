package dev.eotp.core.optical;

import appeng.api.features.P2PTunnelAttunement;
import appeng.api.parts.PartModels;
import appeng.items.parts.PartItem;
import appeng.items.parts.PartModelsHelper;
import dev.eotp.core.EOTPCore;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.*;

public final class OpticalContent {
    public static final DeferredBlock<LensMount> MOUNT = EOTPCore.BLOCKS.register("optical_lens_holder", LensMount::new);
    public static final Supplier<BlockEntityType<LensMountEntity>> HOLDERS = EOTPCore.ENTITIES.register("optical_lens_holder",
            () -> BlockEntityType.Builder.of(LensMountEntity::new,MOUNT.get()).build(null));
    public static final DeferredItem<PartItem<BeamTunnel>> TUNNEL = EOTPCore.ITEMS.register("optical_p2p_tunnel",
            () -> new PartItem<BeamTunnel>(new Item.Properties(), BeamTunnel.class, BeamTunnel::new));
    private static final List<DeferredItem<LensItem>> LENSES = new ArrayList<>();

    public static void register(IEventBus bus) {
        EOTPCore.ITEMS.registerSimpleBlockItem(MOUNT);
        if (net.neoforged.fml.ModList.get().isLoaded("astralsorcery")) StellarLenses.register(bus);
        bus.addListener((NewRegistryEvent event) -> {
            for (var lens : LensTypes.freeze().lenses())
                LENSES.add(EOTPCore.ITEMS.register(lens.id(),() -> new LensItem(lens)));
        });
        bus.addListener((FMLCommonSetupEvent event) ->
                event.enqueueWork(() -> P2PTunnelAttunement.registerAttunementTag(TUNNEL.get())));
        NeoForge.EVENT_BUS.addListener(BeamRoutes::finish);
        NeoForge.EVENT_BUS.addListener(BeamRoutes::stop);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            PartModels.registerModels(PartModelsHelper.createModels(BeamTunnel.class));
            dev.eotp.core.optical.client.LensRenderer.register(bus);
        }
    }
    public static void list(CreativeModeTab.Output output) {
        output.accept(MOUNT.get());
        LENSES.forEach(item -> output.accept(item.get()));
        if (net.neoforged.fml.ModList.get().isLoaded("astralsorcery")) StellarLenses.list(output);
        output.accept(TUNNEL.get());
    }
}
