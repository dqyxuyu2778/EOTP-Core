package dev.eotp.moreplanets;
import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
/** More Planets original stem, basal arms and layered cap geometry; modern height limits. */
public final class CheeseSporeFeature extends Feature<NoneFeatureConfiguration>{
 private final boolean cap;public CheeseSporeFeature(boolean cap){super(NoneFeatureConfiguration.CODEC);this.cap=cap;}
 private static BlockState block(String name){return MorePlanets.CONTENT.get(name).get().defaultBlockState();}
 private static boolean replaceable(WorldGenLevel level,BlockPos pos){var state=level.getBlockState(pos);return state.isAir()||state.is(BlockTags.LEAVES)||state.canBeReplaced()||state.is(MorePlanets.CONTENT.get("cheese_spore_stem").get())||state.is(MorePlanets.CONTENT.get("cheese_spore_flower").get());}
 private static void put(WorldGenLevel level,BlockPos pos,BlockState state){level.setBlock(pos,state,2);}
 private static void prepareSoil(WorldGenLevel level,BlockPos pos){if(level.getBlockState(pos).is(MorePlanets.CONTENT.get("cheese_grass_block").get()))put(level,pos,block("cheese_dirt"));}
 @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){var level=context.level();var random=context.random();BlockPos pos=context.origin();int height=6+random.nextInt(4),clearance=height+random.nextInt(3);
  if(pos.getY()<level.getMinBuildHeight()+1||pos.getY()+Math.max(clearance+1,height+5)>=level.getMaxBuildHeight())return false;
  for(int y=0;y<=clearance+1;y++){int width=y==0?0:y>=clearance-1?2:1;for(int x=-width;x<=width;x++)for(int z=-width;z<=width;z++)if(!replaceable(level,pos.offset(x,y,z)))return false;}
  BlockState soil=level.getBlockState(pos.below());if(!soil.is(MorePlanets.CONTENT.get("cheese_grass_block").get())&&!soil.is(MorePlanets.CONTENT.get("cheese_dirt").get())&&!soil.is(MorePlanets.CONTENT.get("cheese_coarse_dirt").get()))return false;
  prepareSoil(level,pos.below());BlockState stem=block("cheese_spore_stem"),spore=block("cheese_spore_block");
  for(int y=0;y<height;y++)if(replaceable(level,pos.above(y)))put(level,pos.above(y),stem);
  if(cap&&replaceable(level,pos.above(height)))put(level,pos.above(height),spore);
  for(Direction dir:Direction.Plane.HORIZONTAL){BlockPos lower=pos.relative(dir);BlockState arm=stem.setValue(RotatedPillarBlock.AXIS,dir.getAxis());if(replaceable(level,lower)){prepareSoil(level,lower.below());put(level,lower,arm);}put(level,pos.above(height).relative(dir),arm);put(level,pos.above(height+1).relative(dir,2),stem);}
  if(cap)for(int layer=1;layer<=4;layer++){int delta=layer-4,width=1-delta/2;for(int x=-width;x<=width;x++)for(int z=-width;z<=width;z++){BlockPos top=pos.offset(x,height+layer,z);put(level,top.above(),spore);if(Math.abs(x)!=width||Math.abs(z)!=width){if(delta!=0)put(level,top.above(2),spore);if(level.isEmptyBlock(top))put(level,top,spore);}}}
  return true;
 }
}
