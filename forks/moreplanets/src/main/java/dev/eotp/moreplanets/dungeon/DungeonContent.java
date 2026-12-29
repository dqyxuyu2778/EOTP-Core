package dev.eotp.moreplanets.dungeon;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import dev.eotp.moreplanets.MorePlanets;

public final class DungeonContent {
 public static final org.slf4j.Logger LOGGER=com.mojang.logging.LogUtils.getLogger();
 private static final DeferredRegister<StructurePieceType> PIECES=DeferredRegister.create(Registries.STRUCTURE_PIECE,MorePlanets.MOD_ID);
 private static final DeferredRegister<StructureType<?>> STRUCTURES=DeferredRegister.create(Registries.STRUCTURE_TYPE,MorePlanets.MOD_ID);
 private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,MorePlanets.MOD_ID);
 public static final Supplier<StructurePieceType> TEMPLATE_PIECE=PIECES.register("planet_template",()->PlanetTemplatePiece::new);
 public static final Supplier<StructureType<PlanetTemplateStructure>> TEMPLATE_STRUCTURE=STRUCTURES.register("planet_template",()->()->PlanetTemplateStructure.CODEC);
 public static final Supplier<StructurePieceType> PIECE=PIECES.register("planet_dungeon",()->LegacyDungeonPiece::load);
 public static final Supplier<StructureType<PlanetDungeonStructure>> STRUCTURE=STRUCTURES.register("planet_dungeon",()->()->PlanetDungeonStructure.CODEC);
 public static final Supplier<StructureType<NibiruVillageStructure>> VILLAGE=STRUCTURES.register("nibiru_village",()->()->NibiruVillageStructure.CODEC);
 public static final Supplier<StructureType<PlanetMineshaftStructure>> MINESHAFT=STRUCTURES.register("planet_mineshaft",()->()->PlanetMineshaftStructure.CODEC);
 public static final Supplier<StructureType<NibiruMonumentStructure>> MONUMENT=STRUCTURES.register("nibiru_monument",()->()->NibiruMonumentStructure.CODEC);
 public static final Supplier<StructureType<NibiruPyramidStructure>> PYRAMID=STRUCTURES.register("nibiru_pyramid",()->()->NibiruPyramidStructure.CODEC);
 public static final Supplier<StructureType<NibiruJungleStructure>> JUNGLE=STRUCTURES.register("nibiru_jungle_temple",()->()->NibiruJungleStructure.CODEC);
 public static final Supplier<StructureType<NibiruStronghold>> STRONGHOLD=STRUCTURES.register("nibiru_stronghold",()->()->NibiruStronghold.CODEC);
 public static final Supplier<BlockEntityType<DungeonSpawner>> SPAWNER=ENTITIES.register("dungeon_spawner",()->BlockEntityType.Builder.of(DungeonSpawner::new,block("diona_dungeon_spawner"),block("chalos_dungeon_spawner"),block("nibiru_dungeon_spawner")).build(null));
 public static final Supplier<BlockEntityType<TreasureChest>> CHEST=ENTITIES.register("dungeon_chest",()->BlockEntityType.Builder.of(TreasureChest::new,block("alien_chest"),block("alien_berry_chest"),block("cheese_spore_chest"),block("infected_chest"),block("diona_ancient_chest"),block("chalos_ancient_chest"),block("nibiru_ancient_chest"),block("diona_treasure_chest"),block("chalos_treasure_chest"),block("nibiru_treasure_chest")).build(null));
 public static final Supplier<BlockEntityType<VeinPortal>> PORTAL_ENTITY=ENTITIES.register("vein_portal",()->BlockEntityType.Builder.of(VeinPortal::new,block("vein_portal")).build(null));
 public static final Supplier<BlockEntityType<DungeonHazards.EggEntity>> EGG_ENTITY=ENTITIES.register("zelius_egg",()->BlockEntityType.Builder.of(DungeonHazards.EggEntity::new,block("zelius_egg")).build(null));
 public static final Supplier<BlockEntityType<JuicerEgg.Egg>> JUICER_EGG_ENTITY=ENTITIES.register("juicer_egg",()->BlockEntityType.Builder.of(JuicerEgg.Egg::new,block("juicer_egg")).build(null));
 public static final Map<String,Supplier<LegacyDungeonPiece>> ROOM_TYPES=new LinkedHashMap<>();
 public static final ResourceKey<LootTable> COMMON_LOOT=ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","chests/common_space_dungeon"));
 static {
  NibiruVillagePieces.registerVillagePieces();
  ROOM_TYPES.put("NibiruCorridor",NibiruMineshaftPieces.NibiruCorridor::new);
  ROOM_TYPES.put("NibiruCross",NibiruMineshaftPieces.NibiruCross::new);
  ROOM_TYPES.put("NibiruRoom",NibiruMineshaftPieces.NibiruRoom::new);
  ROOM_TYPES.put("NibiruStairs",NibiruMineshaftPieces.NibiruStairs::new);
  ROOM_TYPES.put("DionaCorridor",DionaMineshaftPieces.DionaCorridor::new);
  ROOM_TYPES.put("DionaCross",DionaMineshaftPieces.DionaCross::new);
  ROOM_TYPES.put("DionaRoom",DionaMineshaftPieces.DionaRoom::new);
  ROOM_TYPES.put("DionaStairs",DionaMineshaftPieces.DionaStairs::new);
  ROOM_TYPES.put("MonumentBuilding",NibiruMonumentPieces.MonumentBuilding::new);
  ROOM_TYPES.put("NibiruPyramid",NibiruPyramidPieces.NibiruPyramid::new);
  ROOM_TYPES.put("JungleTemple",NibiruJunglePieces.JungleTemple::new);
  ROOM_TYPES.put("CorridorMP",CorridorMP::new);
  ROOM_TYPES.put("CorridorNibiru",CorridorNibiru::new);
  ROOM_TYPES.put("DungeonStartMP",DungeonStartMP::new);
  ROOM_TYPES.put("DungeonStartNibiru",DungeonStartNibiru::new);
  ROOM_TYPES.put("EntranceCraterMP",EntranceCraterMP::new);
  ROOM_TYPES.put("EntranceCraterNibiru",EntranceCraterNibiru::new);
  ROOM_TYPES.put("RoomBossChalos",RoomBossChalos::new);
  ROOM_TYPES.put("RoomBossDiona",RoomBossDiona::new);
  ROOM_TYPES.put("RoomBossMP",RoomBossMP::new);
  ROOM_TYPES.put("RoomBossNibiru",RoomBossNibiru::new);
  ROOM_TYPES.put("RoomChestMP",RoomChestMP::new);
  ROOM_TYPES.put("RoomChestNibiru",RoomChestNibiru::new);
  ROOM_TYPES.put("RoomEmptyMP",RoomEmptyMP::new);
  ROOM_TYPES.put("RoomEmptyNibiru",RoomEmptyNibiru::new);
  ROOM_TYPES.put("RoomEntranceMP",RoomEntranceMP::new);
  ROOM_TYPES.put("RoomEntranceNibiru",RoomEntranceNibiru::new);
  ROOM_TYPES.put("RoomSpawnerChalos",RoomSpawnerChalos::new);
  ROOM_TYPES.put("RoomSpawnerDiona",RoomSpawnerDiona::new);
  ROOM_TYPES.put("RoomSpawnerMP",RoomSpawnerMP::new);
  ROOM_TYPES.put("RoomSpawnerNibiru",RoomSpawnerNibiru::new);
  ROOM_TYPES.put("RoomTreasureChalos",RoomTreasureChalos::new);
  ROOM_TYPES.put("RoomTreasureDiona",RoomTreasureDiona::new);
  ROOM_TYPES.put("RoomTreasureMP",RoomTreasureMP::new);
  ROOM_TYPES.put("RoomTreasureNibiru",RoomTreasureNibiru::new);

 }
 public static Block block(String name) { return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(MorePlanets.MOD_ID,name)); }
 private static void add(String name,Supplier<? extends Block> factory) { var block=MorePlanets.BLOCKS.register(name,factory);MorePlanets.ITEMS.registerSimpleBlockItem(block); }
 public static void register(IEventBus bus) {
  for(String planet:List.of("diona","chalos","nibiru")) {
   add(planet+"_dungeon_spawner",()->new DungeonSpawner.Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK).noOcclusion()));
   for(String kind:List.of("ancient","treasure"))add(planet+"_"+kind+"_chest",()->new TreasureChest.Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST).strength(kind.equals("treasure")?-1:2.5F,3600000)));
   MorePlanets.ITEMS.registerSimpleItem(planet+"_dungeon_key",new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
  }
  add("cheese_spore_chest",()->new TreasureChest.Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST)));
  add("alien_chest",()->new TreasureChest.Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST).sound(SoundType.METAL).strength(2)));
  add("alien_berry_chest",()->new TreasureChest.Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST)));
  add("alien_berry_oak_bookshelf",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BOOKSHELF)));
  add("infected_chest",()->new TreasureChest.Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST)));
  add("infected_purlonite_cobweb",()->new DungeonHazards.InfectedWeb());
  add("juicer_egg",JuicerEgg::new);
  add("zelius_egg",()->new DungeonHazards.ZeliusEgg());
  add("infected_oak_bookshelf",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BOOKSHELF)));
  add("infected_vines",()->new VineBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.VINE)));
  add("vein_frame",()->new VeinPortal.FrameBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.END_PORTAL_FRAME)));
  MorePlanets.BLOCKS.register("vein_portal",()->new VeinPortal.PortalBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.END_PORTAL).lightLevel(state->15)));
  MorePlanets.ITEMS.register("vein_eye",()->new VeinPortal.EyeItem(new Item.Properties()));
  RuinProcessor.register(bus);DungeonHazards.register(bus);BossContent.register(bus);NibiruMobs.register(bus);NibiruGuardians.register(bus);PIECES.register(bus);STRUCTURES.register(bus);ENTITIES.register(bus);
 }
}
