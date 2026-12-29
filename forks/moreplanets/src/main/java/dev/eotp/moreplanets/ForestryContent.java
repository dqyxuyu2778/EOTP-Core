package dev.eotp.moreplanets;
import java.util.Optional;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.levelgen.feature.*;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
public final class ForestryContent {
 private ForestryContent() {}
 public static final TagKey<Block> FRONOS_SOIL=TagKey.create(Registries.BLOCK,id("fronos_soil"));
 private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,MorePlanets.MOD_ID);
 static {FEATURES.register("cheese_spore",()->new CheeseSporeFeature(true));FEATURES.register("cheese_spore_stem",()->new CheeseSporeFeature(false));FEATURES.register("frolia_tree",()->new FronosTreeFeature(false)); FEATURES.register("oscalea_tree",()->new FronosTreeFeature(true)); FEATURES.register("fronos_shrub",FronosShrubFeature::new);}
 private static ResourceLocation id(String s){return ResourceLocation.fromNamespaceAndPath(MorePlanets.MOD_ID,s);}
 private static Optional<ResourceKey<ConfiguredFeature<?,?>>> feature(String s){return s==null?Optional.empty():Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE,id(s)));}
 public static TreeGrower grower(String family){
  String mega=family.equals("infected_spruce")?"infected_mega_spruce":family.equals("infected_jungle")?"infected_mega_jungle":null;
  String secondary=family.equals("infected_oak")?"infected_fancy_oak":family.equals("alien_berry_oak")?"alien_berry_fancy_oak":null;
  return new TreeGrower("moreplanets_"+family,0.1F,feature(mega),Optional.empty(),feature(family),feature(secondary),Optional.empty(),Optional.empty());
 }
 public static void register(net.neoforged.bus.api.IEventBus bus){
  FEATURES.register(bus);bus.addListener(ForestryContent::setup);
  MorePlanets.block("cheese_spore_stem",()->new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).strength(2F,5F)));
  MorePlanets.block("infected_deadwood_log",()->new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).strength(2F,5F)));
  MorePlanets.block("infected_spruce_log",()->new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_LOG).strength(2F,5F)));
  MorePlanets.block("infected_jungle_log",()->new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_LOG).strength(2F,5F)));
  MorePlanets.block("alien_berry_oak_log",()->new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).strength(2F,5F)));
  MorePlanets.block("oscalea_log",()->new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).strength(2F,5F)));
  MorePlanets.block("frolia_log",()->new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).strength(2F,5F)));
  MorePlanets.block("infected_spruce_leaves",()->new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_LEAVES)));
  MorePlanets.block("infected_jungle_leaves",()->new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_LEAVES)));
  MorePlanets.block("alien_berry_oak_leaves",()->new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)));
  MorePlanets.block("oscalea_leaves",()->new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)));
  MorePlanets.block("frolia_leaves",()->new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)));
  MorePlanets.block("flowering_frolia_leaves",()->new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.FLOWERING_AZALEA_LEAVES)));
  MorePlanets.block("infected_spruce_sapling",()->new PlanetSapling("infected_spruce","infected_soil"));
  MorePlanets.block("infected_jungle_sapling",()->new PlanetSapling("infected_jungle","infected_soil"));
  MorePlanets.block("alien_berry_oak_sapling",()->new PlanetSapling("alien_berry_oak","infected_soil"));
  MorePlanets.block("oscalea_sapling",()->new PlanetSapling("oscalea","fronos_soil"));
  MorePlanets.block("frolia_sapling",()->new PlanetSapling("frolia","fronos_soil"));
  MorePlanets.block("fronos_mushroom",()->new SideMushroomBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BROWN_MUSHROOM)));
 }
 private static void setup(FMLCommonSetupEvent event){event.enqueueWork(()->{FireBlock fire=(FireBlock)Blocks.FIRE;
  fire.setFlammable(MorePlanets.CONTENT.get("cheese_spore_stem").get(),5,20);
  fire.setFlammable(MorePlanets.CONTENT.get("infected_oak_log").get(),5,20);
  fire.setFlammable(MorePlanets.CONTENT.get("infected_deadwood_log").get(),5,20);
  fire.setFlammable(MorePlanets.CONTENT.get("infected_spruce_log").get(),5,20);
  fire.setFlammable(MorePlanets.CONTENT.get("infected_jungle_log").get(),5,20);
  fire.setFlammable(MorePlanets.CONTENT.get("alien_berry_oak_log").get(),5,20);
  fire.setFlammable(MorePlanets.CONTENT.get("oscalea_log").get(),5,20);
  fire.setFlammable(MorePlanets.CONTENT.get("frolia_log").get(),5,20);
  fire.setFlammable(MorePlanets.CONTENT.get("infected_oak_leaves").get(),30,60);
  fire.setFlammable(MorePlanets.CONTENT.get("infected_spruce_leaves").get(),30,60);
  fire.setFlammable(MorePlanets.CONTENT.get("infected_jungle_leaves").get(),30,60);
  fire.setFlammable(MorePlanets.CONTENT.get("alien_berry_oak_leaves").get(),30,60);
  fire.setFlammable(MorePlanets.CONTENT.get("oscalea_leaves").get(),30,60);
  fire.setFlammable(MorePlanets.CONTENT.get("frolia_leaves").get(),30,60);
  fire.setFlammable(MorePlanets.CONTENT.get("flowering_frolia_leaves").get(),30,60);
 });}
 public static final class PlanetSapling extends SaplingBlock {
  private final TagKey<Block> soil;
  public PlanetSapling(String family,String soil){super(grower(family),BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));this.soil=TagKey.create(Registries.BLOCK,id(soil));}
  @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return state.is(soil);}
 }
}
