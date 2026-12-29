package dev.eotp.moreplanets;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.*;

/** Registrations adapted from More Planets (MIT); gameplay services remain native. */
@Mod(MorePlanets.MOD_ID)
public final class MorePlanets {
 public static final String MOD_ID = "moreplanets";
 public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
 public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
 public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
 public static final Map<String, DeferredBlock<Block>> CONTENT = new LinkedHashMap<>();
 static {
  block("diona_rock", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("diona_cobblestone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("diona_surface_rock", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("diona_sub_surface_rock", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("chalos_rock", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("chalos_cobblestone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("cheese_grass_block", () -> new PlanetNature.PlanetGrass("cheese_dirt","cheese_grass"));
  block("cheese_dirt", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT)));
  block("nibiru_rock", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("nibiru_cobblestone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("infected_grass_block", () -> new PlanetNature.PlanetGrass("infected_dirt","infected_grass"));
  block("infected_dirt", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT)));
  block("setrorium_ore", () -> new DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(3,7), BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("illenium_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("diremsium_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("zyptorium_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("inferumite_crystal_ore", () -> new DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(1,5), BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("setrorium_block", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("illenium_block", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("diremsium_block", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("zyptorium_block", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("inferumite_block", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
  block("infected_oak_log", () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG)));
  block("infected_oak_planks", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)));
  block("infected_oak_leaves", () -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)));
  block("infected_oak_sapling", () -> new ForestryContent.PlanetSapling("infected_oak","infected_soil"));
  ITEMS.registerSimpleItem("setrorium_shard", new Item.Properties());
  ITEMS.registerSimpleItem("illenium_ingot", new Item.Properties());
  ITEMS.registerSimpleItem("diremsium_ingot", new Item.Properties());
  ITEMS.registerSimpleItem("zyptorium_ingot", new Item.Properties());
  ITEMS.registerSimpleItem("inferumite_crystal", new Item.Properties());
  TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.moreplanets"))
    .icon(() -> CONTENT.get("setrorium_ore").get().asItem().getDefaultInstance())
    .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get()))).build());
 }
 static void block(String name, Supplier<Block> supplier) {
  DeferredBlock<Block> block = BLOCKS.register(name, supplier);
  CONTENT.put(name, block);
  ITEMS.registerSimpleBlockItem(block);
 }
 public MorePlanets(IEventBus bus, net.neoforged.fml.ModContainer container) { PlanetOreGeneration.register(bus, container); PlanetGroundPatches.register(bus); PlanetCarvers.register(bus); PlanetCraters.register(bus); PlanetEffects.register(); PlanetFishing.register(); ProtectionCapsules.register(); ExpansionContent.register(bus); PlanetEquipment.register(bus); PlanetUtilityItems.register(bus); NibiruBiomeSource.register(bus); ChalosBiomeSource.register(bus); PlanetSubsurface.register(bus); PlanetFluids.register(bus); PlanetGases.register(bus); PlanetNature.register(); MonumentBlocks.register(); MultalicCrystal.register(bus); PurloniteCrystal.register(bus); PlanetWorkstations.register(bus); PlanetSnowballs.register(bus); PlanetProjectiles.register(bus); PlanetSounds.bootstrap(); IndependentContent.register(bus); PlanetLaser.register(bus); PlanetAnimals.register(bus); ExtraNibiruMobs.register(bus); DionaEncounters.register(bus); NibiruVillager.register(bus); VillageSupport.register(bus); DionaRuins.register(bus); SpaceDungeonFeature.register(bus); SpaceChestMinecart.register(bus); PlanetLightningContent.register(bus); KoentusMeteors.register(bus); KoentusGravity.register(bus); NibiruHarvest.register(bus); NibiruFlora.register(bus); PlanetSurfaceFeatures.register(bus); PlanetLandmarks.register(bus); FoundationContent.register(); PlanetDecorativeBlocks.register(); PlanetSpecialBlocks.register(bus); FoodMaterials.register(); BuildingContent.register(bus); OreContent.register(bus); ForestryContent.register(bus); ChalosPlants.register(); ChalosHarvest.register(); FronosVegetation.register(); FronosHarvest.register(bus); FronosFauna.register(bus); FronosPets.register(bus); dev.eotp.moreplanets.dungeon.DungeonContent.register(bus); BLOCKS.register(bus); ITEMS.register(bus); TABS.register(bus); }
}
