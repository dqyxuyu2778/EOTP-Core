package dev.eotp.moreplanets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
/** More Planets' Frolia/Oscalea generation loops, adapted to native feature placement. */
public final class FronosTreeFeature extends Feature<NoneFeatureConfiguration> {
 private final boolean oscalea;
 public FronosTreeFeature(boolean oscalea){super(NoneFeatureConfiguration.CODEC);this.oscalea=oscalea;}
 private static BlockState state(String id){return MorePlanets.CONTENT.get(id).get().defaultBlockState();}
 private static boolean replaceable(BlockState state){return state.isAir()||state.is(BlockTags.LEAVES)||state.is(BlockTags.REPLACEABLE_BY_TREES);}
 @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx){
  var world=ctx.level();var random=ctx.random();var origin=ctx.origin();
  int height=oscalea?random.nextInt(3)+4+random.nextInt(3):random.nextInt(4)+5;
  if(!oscalea&&random.nextBoolean())height+=random.nextInt(2);
  if(origin.getY()<world.getMinBuildHeight()+1||origin.getY()+height+1>=world.getMaxBuildHeight())return false;
  if(!world.getBlockState(origin.below()).is(ForestryContent.FRONOS_SOIL))return false;
  for(int dy=0;dy<=height+1;dy++){
   int radius=dy==0?0:dy>=height-1?2:1;
   for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++)if(!replaceable(world.getBlockState(origin.offset(x,dy,z))))return false;
  }
  Map<BlockPos,BlockState> leaves=new LinkedHashMap<>();
  for(int dy=height-(oscalea?2:3);dy<=height;dy++){
   int k=dy-height;int radius=oscalea?(random.nextBoolean()?2+k/2:1-k/2):1-k/2;
   for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
    if(Math.abs(x)!=radius||Math.abs(z)!=radius||random.nextInt(2)!=0&&k!=0){
     var pos=origin.offset(x,dy,z);
     if(replaceable(world.getBlockState(pos)))leaves.put(pos,state(oscalea?"oscalea_leaves":random.nextInt(10)==0?"flowering_frolia_leaves":"frolia_leaves"));
    }
   }
  }
  world.setBlock(origin.below(),state("fronos_dirt"),3);
  Set<BlockPos> logs=new HashSet<>();
  for(int dy=0;dy<height;dy++){var pos=origin.above(dy);world.setBlock(pos,state(oscalea?"oscalea_log":"frolia_log"),3);logs.add(pos);leaves.remove(pos);}
  // Resolve native leaf distances from the completed trunk, so generated leaves
  // decay correctly when cut down and don't decay spuriously on the first tick.
  Map<BlockPos,Integer> distances=new HashMap<>();ArrayDeque<BlockPos> queue=new ArrayDeque<>(logs);
  logs.forEach(p -> distances.put(p,0));
  while(!queue.isEmpty()){
   var p=queue.removeFirst();int d=distances.get(p)+1;if(d>=7)continue;
   for(var direction:Direction.values()){var next=p.relative(direction);if(leaves.containsKey(next)&&!distances.containsKey(next)){distances.put(next,d);queue.add(next);}}
  }
  leaves.forEach((p,s)->world.setBlock(p,s.setValue(LeavesBlock.DISTANCE,distances.getOrDefault(p,7)),3));
  if(oscalea&&random.nextInt(5)==0){
   for(int dy=0;dy<2;dy++)for(var direction:Direction.Plane.HORIZONTAL){
    if(random.nextInt(4-dy)==0){var p=origin.above(dy).relative(direction.getOpposite());if(world.isEmptyBlock(p))world.setBlock(p,state("fronos_mushroom").setValue(HorizontalDirectionalBlock.FACING,direction),3);}
   }
  }
  return true;
 }
}
