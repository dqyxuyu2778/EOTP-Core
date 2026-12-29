package dev.eotp.moreplanets;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
/** Original biome flower selections/counts and scatter loops in a native feature stage. */
public final class NibiruPlantDecorations extends Feature<NoneFeatureConfiguration>{
 public NibiruPlantDecorations(){super(NoneFeatureConfiguration.CODEC);}
 private static BlockState state(String name){return MorePlanets.CONTENT.get(name).get().defaultBlockState();}
 @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){WorldGenLevel level=context.level();RandomSource random=context.random();BlockPos origin=context.origin();String biome=level.getBiome(level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG,origin.offset(8,0,8))).unwrapKey().map(k->k.location().getPath()).orElse("");
  boolean green=biome.contains("green_vein"),plains=biome.contains("plains"),taiga=biome.contains("taiga"),jungle=biome.contains("jungle"),forest=biome.contains("forest"),swamp=biome.contains("swamp"),desert=biome.contains("desert"),badlands=biome.contains("badlands"),ocean=biome.contains("ocean"),cold=biome.contains("cold_green");
  double noise=Biome.BIOME_INFO_NOISE.getValue((origin.getX()+8)/200D,(origin.getZ()+8)/200D,false);int grass=green?120:plains?(noise<-.8?100:120):taiga?(biome.contains("mega")?100:40):jungle?115:forest?80:swamp?60:1;
  int flowers=badlands?0:green||plains||jungle||ocean?4:swamp?1:2;
  for(int i=0;i<grass;i++){String plant=green?"green_vein_grass":taiga&&random.nextInt(5)>0?"infected_fern":"infected_grass";patch(level,random,randomHeight(level,random,origin,0),plant,64);}
  for(int i=0;i<flowers;i++){String flower=ocean?"infected_seaweed":desert?"batasia_dandelion":green?(cold||random.nextInt(3)>0?"terrapuff_herb":"terrashroom"):swamp?"white_tail":jungle?(random.nextInt(6)>3?"pure_herb":random.nextInt(3)==0?"pyolonia":"vealium_vines"):biome.contains("snow")||biome.contains("ice_spikes")?(random.nextInt(3)>0?"pure_herb":"philipy"):"pure_herb";patch(level,random,randomHeight(level,random,origin,32),flower,64);}
  if(taiga||(plains||green)&&noise>-.8)for(int i=0;i<7;i++)patch(level,random,surface(level,random,origin),taiga?"infected_large_fern":green?"green_vein_tall_grass":"infected_tall_grass",64);
  if(forest)for(int i=0,count=random.nextInt(5)-3;i<count;i++)for(int retry=0;retry<5;retry++)if(patch(level,random,randomHeight(level,random,origin,32),"infected_orange_rose_bush",64))break;
  if(green&&!cold){if(random.nextInt(15)==0){var holder=level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE).getHolder(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE,net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("moreplanets","terrashroom")));holder.ifPresent(h->h.value().place(level,context.chunkGenerator(),random,surface(level,random,origin)));}if(random.nextInt(4)==0)patch(level,random,surface(level,random,origin),"terrashroom",64);}
  if(desert||badlands)for(int i=0,count=desert?10:5;i<count;i++)patch(level,random,randomHeight(level,random,origin,0),"infected_cactus",10);
  int reeds=desert?50:badlands?3:swamp?10:0;for(int i=0;i<reeds;i++){BlockPos start=randomHeight(level,random,origin,0);for(int j=0;j<20;j++){BlockPos pos=start.offset(random.nextInt(4)-random.nextInt(4),0,random.nextInt(4)-random.nextInt(4));BlockState cane=state("infected_sugar_cane");if(level.isEmptyBlock(pos)&&cane.canSurvive(level,pos)){int height=2+random.nextInt(random.nextInt(3)+1);for(int y=0;y<height;y++)if(level.isEmptyBlock(pos.above(y))&&cane.canSurvive(level,pos.above(y)))level.setBlock(pos.above(y),cane,2);}}}
  if(swamp)for(int i=0;i<4;i++)patch(level,random,surface(level,random,origin),"sporelily",10);
  return true;
 }
 private static BlockPos surface(WorldGenLevel level,RandomSource random,BlockPos origin){return level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG,origin.offset(random.nextInt(16),0,random.nextInt(16)));}
 private static BlockPos randomHeight(WorldGenLevel level,RandomSource random,BlockPos origin,int extra){BlockPos top=surface(level,random,origin);int max=Math.max(1,extra==0?top.getY()*2:top.getY()+extra);return new BlockPos(top.getX(),Math.min(level.getMaxBuildHeight()-1,random.nextInt(max)),top.getZ());}
 private static boolean patch(WorldGenLevel level,RandomSource random,BlockPos origin,String name,int tries){BlockState state=state(name);boolean placed=false;for(int i=0;i<tries;i++){BlockPos pos=origin.offset(random.nextInt(8)-random.nextInt(8),random.nextInt(4)-random.nextInt(4),random.nextInt(8)-random.nextInt(8));if(level.isOutsideBuildHeight(pos))continue;boolean empty=name.equals("infected_seaweed")?level.getBlockState(pos).is(PlanetFluids.ALL.get("infected_water_fluid_mp").block.get()):level.isEmptyBlock(pos);if(empty&&state.canSurvive(level,pos)){if(state.getBlock() instanceof DoublePlantBlock){if(level.isEmptyBlock(pos.above())){DoublePlantBlock.placeAt(level,state,pos,2);placed=true;}}else{level.setBlock(pos,state,2);placed=true;}}}return placed;}
}
