package dev.eotp.moreplanets;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Original decorator amounts/heights; native ore and spring placement on the 1.21 feature pipeline. */
public final class PlanetOreGeneration extends Feature<NoneFeatureConfiguration> {
 private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,"moreplanets");
 private static final ModConfigSpec SPEC;
 private static final ModConfigSpec.BooleanValue ALL;
 private static final Map<String,ModConfigSpec.BooleanValue> COMMON=new HashMap<>();
 static {var b=new ModConfigSpec.Builder();b.push("world_generation");ALL=b.define("enableCommonOreGenAllPlanets",true);for(String p:List.of("Diona","Chalos","Nibiru","Fronos"))COMMON.put(p.toLowerCase(Locale.ROOT),b.define("enableCommon"+p+"Ore",true));b.pop();SPEC=b.build();}
 public static void register(IEventBus bus,ModContainer container){FEATURES.register("planet_ores",PlanetOreGeneration::new);FEATURES.register(bus);container.registerConfig(ModConfig.Type.COMMON,SPEC);}
 PlanetOreGeneration(){super(NoneFeatureConfiguration.CODEC);}
 private static Block block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id.contains(":")?id:"moreplanets:"+id));}
 private static final Map<String,int[]> SETTINGS=Map.ofEntries(Map.entry("coal",new int[]{17,20,128}),Map.entry("iron",new int[]{9,20,64}),Map.entry("gold",new int[]{9,2,32}),Map.entry("redstone",new int[]{8,8,16}),Map.entry("diamond",new int[]{8,1,16}),Map.entry("silicon",new int[]{7,3,25}),Map.entry("aluminum",new int[]{7,18,45}),Map.entry("tin",new int[]{7,22,60}),Map.entry("copper",new int[]{7,24,75}),Map.entry("lapis",new int[]{7,1,31}));
 private static void ore(FeaturePlaceContext<NoneFeatureConfiguration> c,String host,String output,int size,int count,int lo,int hi,boolean lapis){
  var config=new OreConfiguration(new BlockMatchTest(block(host)),block(output).defaultBlockState(),size);var random=c.random();
  for(int n=0;n<count;n++){int x=random.nextInt(16),y=lapis?random.nextInt(16)+random.nextInt(16):lo+random.nextInt(hi-lo),z=random.nextInt(16);Feature.ORE.place(config,c.level(),c.chunkGenerator(),random,c.origin().atY(0).offset(x,y,z));}
 }
 private static void ore(FeaturePlaceContext<NoneFeatureConfiguration> c,String host,String output,int size,int count,int lo,int hi){ore(c,host,output,size,count,lo,hi,false);}
 private static void common(FeaturePlaceContext<NoneFeatureConfiguration> c,String planet,String host,String prefix,List<String> ores){if(!ALL.get()&&!COMMON.get(planet).get())return;for(String material:ores){int[] v=SETTINGS.get(material);ore(c,host,prefix+"_"+material+"_ore",v[0],v[1],0,v[2],material.equals("lapis"));}}
 @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
  String biome=c.level().getBiome(c.origin().atY(64)).unwrapKey().orElseThrow().location().getPath();
  String planet=biome.equals("diona_plains")?"diona":biome.startsWith("chalos_")||biome.equals("slimely_stream")?"chalos":biome.startsWith("fronos_")?"fronos":"nibiru";
  String host=planet.equals("fronos")?"fronos_stone":planet+"_rock";
  if(planet.equals("diona")){ore(c,host,"illenium_ore",4,8,0,24);ore(c,host,"setrorium_ore",9,16,0,64);common(c,planet,host,"diona",List.of("aluminum","tin","copper"));ore(c,host,"diona_sub_surface_rock",33,10,0,256);ore(c,host,"albetius_worm_egg_rock",8,8,0,64);}
  else if(planet.equals("chalos")){ore(c,host,"zyptorium_ore",9,8,0,24);ore(c,host,"diremsium_ore",9,16,0,64);ore(c,host,"cheese_milk_ore",4,5,0,256);common(c,planet,host,"chalos",List.of("iron","aluminum","tin","copper"));ore(c,host,"cheese_dirt",33,10,0,256);}
  else {String prefix=planet.equals("fronos")?"fronos":"infected";ore(c,host,prefix+"_dirt",33,10,0,256);common(c,planet,host,prefix,List.of("coal","iron","gold","redstone","diamond","tin","copper","aluminum","silicon","lapis"));ore(c,host,planet.equals("fronos")?"minecraft:gravel":java.util.Set.of("green_vein_fields","cold_green_vein_mountains","green_vein_field_shore").contains(biome)?"purified_gravel":"infected_gravel",33,8,0,256);
   if(planet.equals("nibiru")){ore(c,host,"inferumite_crystal_ore",4,16,0,64);ore(c,host,"oil_ore",4,3,0,36);if(biome.contains("badlands"))ore(c,host,"infected_gold_ore",9,20,32,80);
    if(java.util.Set.of("infected_mountains","infected_mountains_edge","infected_wooded_mountains").contains(biome)){ore(c,host,"infested_nibiru_rock",8,7,0,64);int count=3+c.random().nextInt(6);for(int n=0;n<count;n++){BlockPos p=c.origin().atY(0).offset(8+c.random().nextInt(16),4+c.random().nextInt(28),8+c.random().nextInt(16));if(c.level().getBlockState(p).is(block(host)))c.level().setBlock(p,block("infected_emerald_ore").defaultBlockState(),2);}}
   }
  }
  // Original decorators share one horizontal position for 50 water and 20 lava spring attempts.
  int x=8+c.random().nextInt(16),z=8+c.random().nextInt(16);
  var water=planet.equals("fronos")?Fluids.WATER.defaultFluidState():PlanetFluids.ALL.get(switch(planet){case "diona"->"infected_purlonite_water_fluid";case "chalos"->"cheese_milk_fluid";default->"infected_water_fluid_mp";}).source.get().defaultFluidState();
  var lava=planet.equals("diona")?PlanetFluids.ALL.get("infected_purlonite_lava_fluid").source.get().defaultFluidState():Fluids.LAVA.defaultFluidState();
  for(int n=0;n<70;n++){int y=n<50?c.random().nextInt(c.random().nextInt(248)+8):c.random().nextInt(c.random().nextInt(c.random().nextInt(240)+8)+8);Feature.SPRING.place(new SpringConfiguration(n<50?water:lava,true,4,1,HolderSet.direct(block(host).builtInRegistryHolder())),c.level(),c.chunkGenerator(),c.random(),c.origin().atY(0).offset(x,y,z));}
  return true;
 }
}
