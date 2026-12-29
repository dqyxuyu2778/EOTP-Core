package dev.eotp.moreplanets;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Original three-layer Fronos shrub with native leaf-distance propagation. */
public final class FronosShrubFeature extends Feature<NoneFeatureConfiguration> {
    public FronosShrubFeature(){super(NoneFeatureConfiguration.CODEC);}
    private static BlockState state(String name){return MorePlanets.CONTENT.get(name).get().defaultBlockState();}
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx){
        var level=ctx.level();var random=ctx.random();var ground=ctx.origin();
        while(ground.getY()>level.getMinBuildHeight()&&(level.isEmptyBlock(ground)||level.getBlockState(ground).is(BlockTags.LEAVES)))ground=ground.below();
        if(!level.getBlockState(ground).is(ForestryContent.FRONOS_SOIL)||ground.getY()+3>=level.getMaxBuildHeight())return false;
        var trunk=ground.above();level.setBlock(trunk,state("oscalea_log"),2);
        Map<BlockPos,BlockState> leaves=new LinkedHashMap<>();
        for(int y=0;y<=2;y++){
            int radius=2-y;
            for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
                if(Math.abs(x)==radius&&Math.abs(z)==radius&&random.nextInt(2)==0)continue;
                var pos=trunk.offset(x,y,z);var old=level.getBlockState(pos);
                if(old.isAir()||old.is(BlockTags.LEAVES)||old.is(BlockTags.REPLACEABLE_BY_TREES))
                    leaves.put(pos,state(random.nextInt(10)==0?"flowering_frolia_leaves":"frolia_leaves"));
            }
        }
        Map<BlockPos,Integer> distances=new HashMap<>();distances.put(trunk,0);
        ArrayDeque<BlockPos> queue=new ArrayDeque<>();queue.add(trunk);
        while(!queue.isEmpty()){
            var pos=queue.removeFirst();int distance=distances.get(pos)+1;if(distance>=7)continue;
            for(var direction:Direction.values()){
                var next=pos.relative(direction);
                if(leaves.containsKey(next)&&!distances.containsKey(next)){distances.put(next,distance);queue.add(next);}
            }
        }
        leaves.forEach((pos,leaf)->level.setBlock(pos,leaf.setValue(LeavesBlock.DISTANCE,distances.getOrDefault(pos,7)),2));
        return true;
    }
}
