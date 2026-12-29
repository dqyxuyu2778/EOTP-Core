package dev.eotp.moreplanets;
import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
/** Original flat radius-four Terrashroom canopy, height6..8 and 1/12 doubled height. */
public final class TerrashroomFeature extends Feature<NoneFeatureConfiguration>{
 public TerrashroomFeature(){super(NoneFeatureConfiguration.CODEC);}
 @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){
  var level=context.level();var random=context.random();BlockPos pos=context.origin();int height=6+random.nextInt(3);if(random.nextInt(12)==0)height*=2;
  if(pos.getY()<level.getMinBuildHeight()+1||pos.getY()+height+1>=level.getMaxBuildHeight())return false;
  for(int y=0;y<=height+1;y++){int radius=y<=3?0:3;for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){BlockState state=level.getBlockState(pos.offset(x,y,z));if(!state.isAir()&&!state.is(BlockTags.LEAVES))return false;}}
  BlockState soil=level.getBlockState(pos.below());if(!soil.is(MorePlanets.CONTENT.get("green_vein_grass_block").get())&&!soil.is(MorePlanets.CONTENT.get("terrastone").get()))return false;
  BlockState cap=MorePlanets.CONTENT.get("huge_terrashroom_block").get().defaultBlockState();
  for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
   if(Math.abs(x)==4&&Math.abs(z)==4)continue;BlockPos target=pos.offset(x,height,z);BlockState previous=level.getBlockState(target);if(!previous.canBeReplaced()&&!previous.is(BlockTags.LEAVES))continue;
   boolean north=z==-4||Math.abs(x)==4&&z==-3,south=z==4||Math.abs(x)==4&&z==3,west=x==-4||Math.abs(z)==4&&x==-3,east=x==4||Math.abs(z)==4&&x==3;
   level.setBlock(target,cap.setValue(HugeMushroomBlock.NORTH,north).setValue(HugeMushroomBlock.SOUTH,south).setValue(HugeMushroomBlock.WEST,west).setValue(HugeMushroomBlock.EAST,east).setValue(HugeMushroomBlock.UP,true).setValue(HugeMushroomBlock.DOWN,false),3);
  }
  BlockState stem=cap.setValue(NibiruFlora.HugeTerrashroom.STEM,true).setValue(HugeMushroomBlock.UP,false).setValue(HugeMushroomBlock.DOWN,false);
  for(int y=0;y<height;y++){BlockPos target=pos.above(y);BlockState previous=level.getBlockState(target);if(previous.canBeReplaced()||previous.is(BlockTags.LEAVES))level.setBlock(target,stem,3);}return true;
 }
}
