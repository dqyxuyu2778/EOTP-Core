package dev.eotp.core.dimension;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import dev.eotp.core.dimension.eden.world.features.basic.*;
import dev.eotp.core.dimension.eden.world.features.terrain.*;
import com.mojang.serialization.MapCodec;
import dev.eotp.core.dimension.eden.EdenIslandGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PortDimensions {
    private static final ForkContent.RegistryGroup<MapCodec<? extends ChunkGenerator>> GENERATORS =
            ForkContent.create(Registries.CHUNK_GENERATOR);
    private static final ForkContent.RegistryGroup<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES =
            ForkContent.create(Registries.FEATURE);
    private static final ForkContent.RegistryGroup<MapCodec<? extends net.minecraft.world.level.biome.BiomeSource>> BIOME_SOURCES = ForkContent.create(Registries.BIOME_SOURCE);
    private static final ForkContent.RegistryGroup<MapCodec<? extends net.minecraft.world.level.levelgen.SurfaceRules.RuleSource>> RULES = ForkContent.create(Registries.MATERIAL_RULE);
    static {
        RULES.register("biome_surface_choice", () -> BiomeSurfaceChoice.CODEC.codec());
        RULES.register("betterend/crystal_surface", () -> CrystalSurface.CODEC.codec());
        FEATURES.register("betterend/lumecorn", dev.eotp.core.dimension.end.Lumecorn::new);
        for (var plant : dev.eotp.core.dimension.end.EndMeadows.PLANTS) {
            if (plant.getId().getPath().equals("betterend/creeping_moss")) {
                FEATURES.register("betterend/creeping_moss_rare", () -> new dev.eotp.core.dimension.end.CrystalGrassFeature(plant, 3));
            } else {
                FEATURES.register(plant.getId().getPath(), () -> new dev.eotp.core.dimension.end.CrystalGrassFeature(plant, 5));
            }
        }
        for (var plant : dev.eotp.core.dimension.end.DryShrubland.PLANTS) {
            FEATURES.register(plant.getId().getPath(), () -> new dev.eotp.core.dimension.end.CrystalGrassFeature(plant, 5));
        }
        FEATURES.register("betterend/crystal_grass", dev.eotp.core.dimension.end.CrystalGrassFeature::new);
        RULES.register("betterend/painted_bands", () -> PaintedBands.CODEC.codec());
        BIOME_SOURCES.register("eden_biomes", () -> dev.eotp.core.dimension.eden.EdenBiomeSource.CODEC);
        FEATURES.register("edenring/slate_layer", () -> new StoneLayer(Blocks.DEEPSLATE));
        FEATURES.register("edenring/calcite_layer", () -> new StoneLayer(Blocks.CALCITE));
        FEATURES.register("edenring/tuff_layer", () -> new StoneLayer(Blocks.TUFF));
        FEATURES.register("edenring/ore_mossy_cobble", () -> new DepthScatterFeature(Blocks.MOSSY_COBBLESTONE, Blocks.STONE, Blocks.DEEPSLATE, Blocks.CALCITE, Blocks.TUFF));
        FEATURES.register("edenring/ore_cobble", () -> new DepthScatterFeature(Blocks.COBBLESTONE, Blocks.STONE, Blocks.DEEPSLATE, Blocks.CALCITE, Blocks.TUFF));
        FEATURES.register("edenring/ore_coal", () -> new DepthScatterFeature(Blocks.COAL_ORE, 20, 5, Blocks.STONE, Blocks.DEEPSLATE, Blocks.CALCITE, Blocks.TUFF));
        FEATURES.register("edenring/ore_iron", () -> new DepthScatterFeature(Blocks.IRON_ORE, 16, 4, Blocks.STONE, Blocks.DEEPSLATE, Blocks.CALCITE, Blocks.TUFF));
        FEATURES.register("edenring/ore_copper", () -> new DepthScatterFeature(Blocks.COPPER_ORE, 16, 4, Blocks.STONE, Blocks.DEEPSLATE, Blocks.CALCITE, Blocks.TUFF));
        FEATURES.register("edenring/ore_gold", () -> new DepthScatterFeature(Blocks.GOLD_ORE, 8, 2, Blocks.STONE, Blocks.DEEPSLATE, Blocks.CALCITE, Blocks.TUFF));
        FEATURES.register("edenring/layered_iron", () -> new LayeredBulbFeature(new Block[] { Blocks.RAW_IRON_BLOCK, Blocks.IRON_ORE }, 32, 6, Blocks.STONE, Blocks.DEEPSLATE, Blocks.CALCITE, Blocks.TUFF));
        FEATURES.register("edenring/layered_copper", () -> new LayeredBulbFeature(new Block[] { Blocks.RAW_COPPER_BLOCK, Blocks.COPPER_ORE }, 32, 6, Blocks.STONE, Blocks.DEEPSLATE, Blocks.CALCITE, Blocks.TUFF));
        FEATURES.register("edenring/layered_gold", () -> new LayeredBulbFeature(new Block[] { Blocks.RAW_GOLD_BLOCK, Blocks.GOLD_ORE }, 16, 4, Blocks.STONE, Blocks.DEEPSLATE, Blocks.CALCITE, Blocks.TUFF));
        FEATURES.register("edenring/gravilite_debris", () -> new GraviliteDebrisFeature());
        FEATURES.register("edenring/gravilite_crystal", () -> new GraviliteCrystalFeature());
        FEATURES.register("edenring/mycotic_grass", () -> new ScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.MYCOTIC_GRASS.get()));
        FEATURES.register("edenring/golden_grass", () -> new ScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.GOLDEN_GRASS.get()));
        FEATURES.register("edenring/copper_grass", () -> new ScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.COPPER_GRASS.get()));
        FEATURES.register("edenring/iron_grass", () -> new ScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.IRON_GRASS.get()));
        FEATURES.register("edenring/gold_grass", () -> new ScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.GOLD_GRASS.get()));
        FEATURES.register("edenring/lonlix", () -> new ScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.LONLIX.get()));
        FEATURES.register("edenring/tall_mycotic_grass", () -> new DoubleScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.TALL_MYCOTIC_GRASS.get(), 8));
        FEATURES.register("edenring/tall_copper_grass", () -> new DoubleScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.TALL_COPPER_GRASS.get(), 6));
        FEATURES.register("edenring/tall_iron_grass", () -> new DoubleScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.TALL_IRON_GRASS.get(), 6));
        FEATURES.register("edenring/tall_gold_grass", () -> new DoubleScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.TALL_GOLD_GRASS.get(), 6));
        FEATURES.register("edenring/violum_dense", () -> new DoubleScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.VIOLUM.get()));
        FEATURES.register("edenring/violum_rare", () -> new DoubleScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.VIOLUM.get()));
        FEATURES.register("edenring/pulse_tree", () -> new dev.eotp.core.dimension.eden.world.features.trees.PulseTreeFeature());
        FEATURES.register("betternether/wart_tree",dev.eotp.core.dimension.nether.WartTreeFeature::new);
        FEATURES.register("betternether/crimson_pine", () -> new NetherTemplateTree("crimson_pine", -1, -1, -1, 0, 0));
        FEATURES.register("betternether/big_warped_tree", () -> new NetherTemplateTree("warped_tree", -1, -1, -1, -1, -3));
        FEATURES.register("betternether/old_red_mushroom", () -> new NetherTemplateTree("red_mushroom", -1, 0, 0, -3, -3, -1, -4));
        FEATURES.register("betternether/old_brown_mushroom", () -> new NetherTemplateTree("brown_mushroom", -2, -3, -2, -1));
        FEATURES.register("betternether/crimson_glow_tree", () -> new NetherTemplateTree("crimson_glow_tree", 0, 0, 0, 0));
        FEATURES.register("betterend/crashed_ship", dev.eotp.core.dimension.end.CrashedShipFeature::new);
        FEATURES.register("betterend/ice_star", dev.eotp.core.dimension.end.IceStarFeature::new);
        FEATURES.register("betterend/ore_layer", EndOreLayer::new);
        FEATURES.register("edenring/grass_floor", () -> new FloorScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.EDEN_GRASS.get(), true, dev.eotp.core.dimension.eden.EdenFlora.EDEN_MYCELIUM.get(), Blocks.SAND));
        FEATURES.register("edenring/moss_floor", () -> new FloorScatterFeature(Blocks.MOSS_BLOCK, dev.eotp.core.dimension.eden.EdenFlora.EDEN_GRASS.get(), Blocks.DIRT));
        FEATURES.register("edenring/cobble_floor", () -> new FloorScatterFeature(Blocks.MOSSY_COBBLESTONE, dev.eotp.core.dimension.eden.EdenFlora.EDEN_GRASS.get(), Blocks.DIRT));
        FEATURES.register("edenring/gravel_floor", () -> new FloorScatterFeature(Blocks.GRAVEL, Blocks.SAND));
        FEATURES.register("edenring/small_island", () -> new SmallIslandFeature());
        FEATURES.register("edenring/roots", () -> new dev.eotp.core.dimension.eden.world.features.plants.RootsFeature());
        FEATURES.register("edenring/moss_layer", () -> new ScatterFeature(Blocks.MOSS_CARPET));
        FEATURES.register("edenring/eden_moss_layer", () -> new ScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.EDEN_MOSS.get()));
        FEATURES.register("edenring/parignum", () -> new SixSideScatter((dev.eotp.core.dimension.eden.blocks.SixSidePlant) dev.eotp.core.dimension.eden.EdenFlora.PARIGNUM.get()));
        FEATURES.register("edenring/aquatus", dev.eotp.core.dimension.eden.world.features.plants.AquatusFeature::new);
        FEATURES.register("edenring/eden_vine", dev.eotp.core.dimension.eden.world.features.plants.VineFeature::new);
        FEATURES.register("edenring/auritis_tree", dev.eotp.core.dimension.eden.world.features.trees.AuritisTreeFeature::new);
        FEATURES.register("edenring/brain_tree", dev.eotp.core.dimension.eden.world.features.trees.BrainTreeFeature::new);
        FEATURES.register("edenring/limphium", dev.eotp.core.dimension.eden.world.features.plants.LimphiumFeature::new);
        FEATURES.register("edenring/balloon_mushroom_small", () -> new ScatterFeature(dev.eotp.core.dimension.eden.EdenFlora.BALLOON_MUSHROOM_SMALL.get()));
        FEATURES.register("edenring/tall_balloon_mushroom", () -> new dev.eotp.core.dimension.eden.world.features.plants.TallMushroomFeature());
        FEATURES.register("edenring/balloon_mushroom_tree", () -> new dev.eotp.core.dimension.eden.world.features.trees.BalloonMushroomTreeFeature());
        FEATURES.register("edenring/old_balloon_mushroom_tree", () -> new dev.eotp.core.dimension.eden.world.features.trees.OldBalloonMushroomTreeFeature());
        FEATURES.register("edenring/stone_pillar", dev.eotp.core.dimension.eden.StonePillar::new);
        FEATURES.register("edenring/volvox", dev.eotp.core.dimension.eden.world.features.plants.VolvoxFeature::new);
        GENERATORS.register("eden_islands", () -> EdenIslandGenerator.ISLAND_CODEC);
    }

    public static void register(IEventBus bus) {
        dev.eotp.core.dimension.structure.BridgeRegistration.register(bus);
        dev.eotp.core.dimension.structure.LakeRegistration.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(dev.eotp.core.dimension.end.EnderscapeLayers::setup);
        dev.eotp.core.dimension.ecology.EcologicalBlock.initialize();
        dev.eotp.core.dimension.ecology.EcologyAtmosphere.register(bus);
        dev.eotp.core.dimension.ecology.EcologyFeatures.register(bus);
        dev.eotp.core.dimension.ecology.EcologyPlacements.register(bus);
        BIOME_SOURCES.register(bus);
        RULES.register(bus);

        GENERATORS.register(bus);
        FEATURES.register(bus);
        dev.eotp.core.dimension.eden.EdenDevices.register(bus);
        dev.eotp.core.dimension.eden.EdenFlora.register();
        PortEndDust.register(bus);
        dev.eotp.core.dimension.nether.NetherOres.register(bus);
        dev.eotp.core.dimension.nether.NetherEquipment.register(bus);
        dev.eotp.core.dimension.nether.NetherGlass.register();
        dev.eotp.core.dimension.nether.NetherTempleBlocks.register();
        dev.eotp.core.dimension.nether.NetherSeedlings.register();
        dev.eotp.core.dimension.end.IceStarBlocks.register(bus);
        dev.eotp.core.dimension.end.CrystalMountainBlocks.register(bus);
        dev.eotp.core.dimension.end.EndMeadows.register(bus);
        dev.eotp.core.dimension.end.EndTools.register();
        dev.eotp.core.dimension.end.EndArmor.register(bus);
        dev.eotp.core.dimension.end.PetalAndLamp.register();
        dev.eotp.core.dimension.end.EndPathBlock.register();
        dev.eotp.core.dimension.end.EndFlowerPot.register();
        dev.eotp.core.dimension.end.VillageEquipment.register();
        dev.eotp.core.dimension.structure.EndVillageElement.register(bus);
        dev.eotp.core.dimension.structure.city.NetherCityRegistry.register(bus);
        dev.eotp.core.dimension.nether.CityFurnishings.register();
        dev.eotp.core.dimension.end.EndSapling.register();
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, PortDimensions::showPlantingMaterials);
        dev.eotp.core.dimension.machine.EndAnvils.register(bus);
        dev.eotp.core.dimension.end.PortEnchantments.register(bus);
        dev.eotp.core.dimension.end.DryShrubland.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("terrablender") &&
                net.neoforged.fml.ModList.get().isLoaded("kubejs")) bus.addListener(DimensionRegions::setup);
        dev.eotp.core.dimension.machine.PortFurnace.register(bus);
        dev.eotp.core.dimension.machine.BNBrewingStand.register(bus);
        dev.eotp.core.dimension.nether.OldWoods.register(bus);
        dev.eotp.core.dimension.nether.Fireflies.register(bus);
        dev.eotp.core.dimension.fauna.Fauna.register(bus);
        PortRecords.register(bus);
        WoodUtilities.register(bus);
        dev.eotp.core.dimension.furniture.Seats.register(bus);
        dev.eotp.core.dimension.furniture.WoodContainers.register(bus);
        dev.eotp.core.dimension.furniture.PortBoats.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(PortWoodUse::strip);
        dev.eotp.core.dimension.nether.HiveContent.register(bus);
        dev.eotp.core.dimension.machine.EndPedestals.register(bus);
        dev.eotp.core.dimension.machine.EternalPortals.register(bus);
        dev.eotp.core.dimension.nether.NetherProgress.register(bus);
        dev.eotp.core.dimension.machine.EndStoneSmelter.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(dev.eotp.core.dimension.end.EndBonusLoot::onLootTableLoad);
    }

    private static void showPlantingMaterials(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS) return;
        for (var namespace : java.util.List.of(ForkContent.END, ForkContent.NETHER)) {
            var key = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(namespace, "planting_materials"));
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(key).forEach(holder -> {
                var stack = holder.value().getDefaultInstance();
                if (!stack.isEmpty() && event.getParentEntries().stream().noneMatch(existing -> existing.is(holder))) {
                    event.accept(stack);
                }
            });
        }
    }
}
