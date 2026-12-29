package dev.eotp.core.compat.chemlib;

import com.mojang.logging.LogUtils;
import dev.eotp.core.EOTPCore;
import com.smashingmods.chemlib.api.MatterState;
import com.smashingmods.chemlib.api.MetalType;
import com.smashingmods.chemlib.common.items.ElementItem;
import com.smashingmods.chemlib.registry.ChemicalRegistry;
import com.smashingmods.chemlib.registry.ItemRegistry;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;

public final class ChemLibIntegration {
    private ChemLibIntegration() {}

    public static void register(IEventBus bus) {
        bus.addListener((NewRegistryEvent event) -> registerElements());
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(ChemLibIntegration::verify));
        var charts = DeferredRegister.createItems(EOTPCore.MOD_ID);
        var table = charts.register(OtherworldTableItem.NAME, OtherworldTableItem::new);
        charts.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (EOTPCore.id("main").equals(event.getTabKey().location())) event.accept(table.get());
        });
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ElementModels.register(bus);
            PeriodicTableClient.register(bus);
        }
    }

    private static void registerElements() {
        // Mod constructors and KubeJS startup scripts are complete, the item registry is still open.
        var occupied = new HashSet<String>();
        for (var registry : List.of(ItemRegistry.REGISTRY_ELEMENTS, ItemRegistry.REGISTRY_COMPOUNDS,
                ItemRegistry.REGISTRY_METAL_DUSTS, ItemRegistry.REGISTRY_COMPOUND_DUSTS,
                ItemRegistry.REGISTRY_INGOTS, ItemRegistry.REGISTRY_NUGGETS, ItemRegistry.REGISTRY_PLATES,
                ItemRegistry.REGISTRY_BLOCK_ITEMS, ItemRegistry.REGISTRY_MISC_ITEMS))
            for (var entry : registry.getEntries()) occupied.add(entry.getId().getPath());
        for (var compound : ChemicalRegistry.COMPOUNDS_JSON.getAsJsonArray("compounds"))
            occupied.add(compound.getAsJsonObject().get("name").getAsString());

        var definitions = ElementCatalog.INSTANCE.freeze(ChemicalRegistry.ELEMENTS_JSON, occupied);
        // Register only the element. ChemLib's bulk importer would also create replacement metals.
        for (var definition : definitions)
            ItemRegistry.REGISTRY_ELEMENTS.register(definition.name(), () -> new ScriptedElement(definition));
    }

    private static void verify() {
        int ingots = 0, blocks = 0;
        for (var d : ElementCatalog.INSTANCE.definitions()) {
            var element = ItemRegistry.getElementByName(d.name()).orElseThrow();
            if (!(element instanceof ScriptedElement) || ItemRegistry.getElementByAtomicNumber(d.number()).orElse(null) != element
                    || !d.id().equals(BuiltInRegistries.ITEM.getKey(element)))
                throw new IllegalStateException("ChemLib lookup mismatch for " + d.id());
            if (d.ingot() != null) {
                if (!BuiltInRegistries.ITEM.containsKey(d.ingot())) throw new IllegalStateException(d.id() + " references missing ingot " + d.ingot());
                ingots++;
            }
            if (d.block() != null) {
                if (!BuiltInRegistries.BLOCK.containsKey(d.block()) || !BuiltInRegistries.ITEM.containsKey(d.block())
                        || BuiltInRegistries.BLOCK.get(d.block()).asItem() != BuiltInRegistries.ITEM.get(d.block()))
                    throw new IllegalStateException(d.id() + " references missing storage block or block item " + d.block());
                blocks++;
            }
        }
        LogUtils.getLogger().info("[EOTP] ChemLib verified {} scripted elements, {} existing ingots, {} existing blocks",
                ElementCatalog.INSTANCE.definitions().size(), ingots, blocks);
    }

    public static final class ScriptedElement extends ElementItem {
        private final ElementCatalog.Definition definition;
        ScriptedElement(ElementCatalog.Definition d) {
            super(d.name(), d.number(), d.symbol(), d.group(), d.period(),
                    MatterState.valueOf(d.state().toUpperCase(Locale.ROOT)),
                    MetalType.valueOf(d.kind().toUpperCase(Locale.ROOT)), d.artificial(), d.hex(), List.of());
            this.definition = d;
        }

        @Override public int getColor(ItemStack stack, int tintIndex) {
            // Keep getColor() meaningful for chemistry. Only pre-painted item layers bypass tint.
            return definition.texture() == null ? super.getColor(stack, tintIndex) : -1;
        }
    }
}
