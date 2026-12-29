package dev.eotp.core.p2p;

import appeng.api.features.P2PTunnelAttunement;
import appeng.api.parts.IPartItem;
import appeng.api.parts.PartModels;
import appeng.items.parts.PartItem;
import appeng.items.parts.PartModelsHelper;
import appeng.parts.p2p.P2PTunnelPart;
import dev.eotp.core.EOTPCore;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;

/** AE owns the parts, channels, memory cards, frequency LEDs and Jade state. */
public final class TunnelParts {
    private static final List<Supplier<? extends Item>> ITEMS = new ArrayList<>();
    private TunnelParts() {}

    public static void register(IEventBus bus) {
        var mods = ModList.get();
        if (mods.isLoaded("create")) KineticTunnel.register();
        if (mods.isLoaded("embers")) EmberTunnel.register(bus);
        if (mods.isLoaded("iceandfire") && hasBreathApi()) DragonTunnel.register();
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            for (var item : ITEMS) P2PTunnelAttunement.registerAttunementTag(item.get());
        }));
    }

    private static boolean hasBreathApi() {
        try {
            Class.forName("com.iafenvoy.iceandfire.api.DragonBreathReceiver", false, TunnelParts.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException absent) {
            return false;
        }
    }

    static <P extends P2PTunnelPart<P>> void add(String id, Class<P> part, Function<IPartItem<P>, P> factory) {
        ITEMS.add(EOTPCore.ITEMS.register(id, () -> new PartItem<P>(new Item.Properties(), part, factory)));
        if (FMLEnvironment.dist == Dist.CLIENT) PartModels.registerModels(PartModelsHelper.createModels(part));
    }

    public static void display(CreativeModeTab.Output output) {
        for (var item : ITEMS) output.accept(item.get());
    }
}
