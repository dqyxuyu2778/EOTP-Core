package dev.eotp.moreplanets;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Original circular river-bed deposits and 64-attempt scattered infected dirt. */
public final class PlanetGroundPatches extends Feature<NoneFeatureConfiguration>{
 private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,"moreplanets");
 PlanetGroundPatches(){super(NoneFeatureConfiguration.CODEC);}
 public static void register(IEventBus bus){FEATURES.register("planet_ground_patches",PlanetGroundPatches::new);FEATURES.register(bus);}
 private static Block block(String s){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(s.contains(":")?s:"moreplanets:"+s));}
 private static BlockPos surface(FeaturePlaceContext<?> c,Heightmap.Types map){return c.level().getHeightmapPos(map,c.origin().offset(8+c.random().nextInt(16),0,8+c.random().nextInt(16)));}
 private static void deposit(FeaturePlaceContext<?> c,boolean fronos,String type,int maximum,int dy){BlockPos pos=surface(c,Heightmap.Types.OCEAN_FLOOR_WG);Block water=fronos?Blocks.WATER:PlanetFluids.ALL.get("infected_water_fluid_mp").block.get();if(!c.level().getBlockState(pos).is(water))return;int radius=2+c.random().nextInt(maximum-2);Block dirt=block(fronos?"fronos_dirt":"infected_dirt"),grass=block(fronos?"fronos_grass_block":"infected_grass_block"),clay=fronos?Blocks.CLAY:block("infected_clay"),output=block((fronos?"minecraft:":"infected_")+type);
  for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++)if(x*x+z*z<=radius*radius)for(int y=-dy;y<=dy;y++){BlockPos p=pos.offset(x,y,z);var state=c.level().getBlockState(p);if(state.is(dirt)||state.is(type.equals("clay")?clay:grass))c.level().setBlock(p,output.defaultBlockState(),2);}
 }
 private static void vines(FeaturePlaceContext<?> c,BlockPos center){for(int n=0;n<64;n++){var r=c.random();BlockPos p=center.offset(r.nextInt(8)-r.nextInt(8),r.nextInt(4)-r.nextInt(4),r.nextInt(8)-r.nextInt(8));if(c.level().isEmptyBlock(p)&&c.level().getBlockState(p.below()).is(block("infected_grass_block")))c.level().setBlock(p.below(),block("infected_vines_dirt").defaultBlockState(),2);}}
 @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){String biome=c.level().getBiome(c.origin().atY(64)).unwrapKey().orElseThrow().location().getPath();boolean fronos=biome.startsWith("fronos_");deposit(c,fronos,"clay",4,1);if(!biome.contains("swamp")){for(int n=0;n<3;n++)deposit(c,fronos,"sand",7,2);deposit(c,fronos,"gravel",6,2);}if(fronos)return true;
  if((biome.contains("forest")||biome.contains("jungle")||biome.contains("swamp")||biome.contains("taiga"))&&c.random().nextInt(25)==0)vines(c,surface(c,Heightmap.Types.WORLD_SURFACE_WG));
  int patches=biome.equals("infected_infested_plains")?16:biome.contains("dead_savanna")&&Biome.BIOME_INFO_NOISE.getValue((c.origin().getX()+8)/200D,(c.origin().getZ()+8)/200D,false)>-.8?12:0;
  for(int n=0;n<patches;n++){BlockPos p=surface(c,Heightmap.Types.WORLD_SURFACE_WG);if(c.level().getBlockState(p.below()).is(block("infected_grass_block")))vines(c,p);}
  if(java.util.Set.of("infected_mountains","infected_mountains_edge","infected_wooded_mountains").contains(biome))for(int n=0;n<24;n++)new PlanetLandmarks.WorldGenMultalicCrystal().generate(c.level(),c.random(),c.origin().atY(0).offset(c.random().nextInt(16),4+c.random().nextInt(28),c.random().nextInt(16)));
  return true;
 }
}
