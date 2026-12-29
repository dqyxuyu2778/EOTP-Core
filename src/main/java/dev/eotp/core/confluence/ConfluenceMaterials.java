package dev.eotp.core.confluence;

import dev.eotp.core.EOTPCore;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

public final class ConfluenceMaterials {
    private static final List<DeferredItem<?>> materials = new ArrayList<>();

    public static final List<String> CASING_NAMES = List.of("quarkium_casing", "neutrium_casing");
    private static final List<DeferredItem<?>> casings = new ArrayList<>();

    private ConfluenceMaterials() {}

    public static void displayCasings(CreativeModeTab.Output out) {
        casings.forEach(item -> out.accept(item.get()));
    }

    public static void register(IEventBus bus) {
        for (String name : List.of(
                "singularity_fragment", "singularium_ingot",
                "solar_fragment", "solarnium_ingot",
                "nova_fragment", "novium_ingot",
                "up_quark", "down_quark", "quark_fragment", "quarkium_ingot",
                "vortex_fragment", "vortexium_ingot",
                "neutron_fragment", "neutrium_ingot",
                "stardust_fragment", "stardustium_ingot",
                "blue_giant_fragment", "blue_giantium_ingot",
                "comet_fragment", "cometium_ingot",
                "nebula_fragment", "nebulium_ingot",
                "soul_of_voight", "soul_of_light", "soul_of_night", "soul_of_flight",
                "soul_of_fright", "soul_of_might", "soul_of_sight", "soul_of_bright")) {
            materials.add(EOTPCore.ITEMS.registerSimpleItem(name));
        }
        for (String name : CASING_NAMES) {
            var block = EOTPCore.BLOCKS.registerSimpleBlock(name, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
            casings.add(EOTPCore.ITEMS.registerSimpleBlockItem(block));
        }
        bus.addListener(ConfluenceMaterials::addToTabs);
    }

    private static void addToTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) materials.forEach(item -> event.accept(item.get()));
    }
}
