package dev.eotp.moreplanets;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.tags.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
/** Native falling sand, snow layers, ice and grass, with the original planetary soils/liquids. */
public final class PlanetNature {
 static Block block(String name){return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("moreplanets",name));}
 public static void register(){
  MorePlanets.block("infected_sand",()->new ColoredFallingBlock(new net.minecraft.util.ColorRGBA(0xff8a3924),BlockBehaviour.Properties.ofFullCopy(Blocks.SAND)));
  MorePlanets.block("infected_gravel",()->new ColoredFallingBlock(new net.minecraft.util.ColorRGBA(0xff834e41),BlockBehaviour.Properties.ofFullCopy(Blocks.GRAVEL)));
  MorePlanets.block("infected_clay",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY)));
  MorePlanets.block("infected_ice",()->new InfectedIce());
  MorePlanets.block("infected_packed_ice",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.PACKED_ICE).friction(.98F)));
  for(String prefix:java.util.List.of("infected","purified")){
   MorePlanets.block(prefix+"_snow_layer",()->new SnowLayerBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SNOW)));
   MorePlanets.block(prefix+"_snow",()->new SnowCube());
  }
  MorePlanets.block("green_vein_grass_block",()->new PlanetGrass("infected_dirt","green_vein_grass"));
 }
 public static final class PlanetPlant extends BushBlock {
  public PlanetPlant(){this(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS));}
  public PlanetPlant(Properties properties){super(properties);}
  @Override public com.mojang.serialization.MapCodec<PlanetPlant> codec(){return simpleCodec(PlanetPlant::new);}
  @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return state.is(BlockTags.DIRT)||state.is(ForestryContent.FRONOS_SOIL)||state.is(block("infected_dirt"))||state.is(block("infected_grass_block"))||state.is(block("green_vein_grass_block"))||state.is(block("cheese_dirt"))||state.is(block("cheese_grass_block"));}
 }
 public static final class PlanetGrass extends GrassBlock {
  private final String dirt,plant;
  public PlanetGrass(String dirt,String plant){super(BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK));this.dirt=dirt;this.plant=plant;}
  @Override protected void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
   if(!level.isAreaLoaded(pos,3))return;BlockState above=level.getBlockState(pos.above());
   if(level.getMaxLocalRawBrightness(pos.above())<4&&above.getLightBlock(level,pos.above())>2){level.setBlockAndUpdate(pos,block(dirt).defaultBlockState());return;}
   if(level.getMaxLocalRawBrightness(pos.above())>=9)for(int i=0;i<4;i++){
    BlockPos q=pos.offset(random.nextInt(3)-1,random.nextInt(5)-3,random.nextInt(3)-1);
    if(level.getBlockState(q).is(block(dirt))&&level.getMaxLocalRawBrightness(q.above())>=4&&level.getBlockState(q.above()).getLightBlock(level,q.above())<=2)level.setBlockAndUpdate(q,defaultBlockState().setValue(SNOWY,level.getBlockState(q.above()).is(BlockTags.SNOW)));
   }
  }
  @Override public void performBonemeal(ServerLevel level,RandomSource random,BlockPos pos,BlockState state){
   outer:for(int i=0;i<128;i++){
    BlockPos q=pos.above();for(int j=0;j<i/16;j++){q=q.offset(random.nextInt(3)-1,(random.nextInt(3)-1)*random.nextInt(3)/2,random.nextInt(3)-1);if(!level.getBlockState(q.below()).is(this)||level.getBlockState(q).isCollisionShapeFullBlock(level,q))continue outer;}
    BlockState growth=block(plant).defaultBlockState();if(level.isEmptyBlock(q)&&growth.canSurvive(level,q))level.setBlock(q,growth,3);
   }
  }
 }
 private static final class SnowCube extends Block {
  SnowCube(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.SNOW_BLOCK).randomTicks());}
  @Override protected void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){if(level.getBrightness(LightLayer.BLOCK,pos)>11){dropResources(state,level,pos);level.removeBlock(pos,false);}}
 }
 private static final class InfectedIce extends IceBlock {
  InfectedIce(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.ICE));}
  @Override protected void melt(BlockState state,Level level,BlockPos pos){if(level.dimensionType().ultraWarm())level.removeBlock(pos,false);else{level.setBlockAndUpdate(pos,PlanetFluids.state("infected_water_fluid_mp"));level.neighborChanged(pos,PlanetFluids.ALL.get("infected_water_fluid_mp").block.get(),pos);}}
  @Override public void playerDestroy(Level level,Player player,BlockPos pos,BlockState state,BlockEntity entity,ItemStack tool){
   player.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(this));player.causeFoodExhaustion(.025F);dropResources(state,level,pos,entity,player,tool);
   if(!EnchantmentHelper.hasTag(tool,EnchantmentTags.PREVENTS_ICE_MELTING)){
    if(level.dimensionType().ultraWarm()){level.removeBlock(pos,false);return;}
    BlockState below=level.getBlockState(pos.below());if(below.blocksMotion()||below.liquid())level.setBlockAndUpdate(pos,PlanetFluids.state("infected_water_fluid_mp"));
   }
  }
 }
}
