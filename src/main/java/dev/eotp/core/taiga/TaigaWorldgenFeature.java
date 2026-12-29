// SPDX-License-Identifier: GPL-3.0-only
// Adapted from TAIGA WorldGen/Generator, 4ba49b23a3683146e0164a55df0a11f4dfc1abf5.
// Modern adaptation uses native OreFeature, bounded WorldGenLevel writes and current world bottom.
package dev.eotp.core.taiga;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;

/** One bounded invocation per decorated chunk; no chunk-load hooks, retrospective generation or shared caches. */
public final class TaigaWorldgenFeature extends Feature<NoneFeatureConfiguration> {
    private final String region;
    public TaigaWorldgenFeature(String region) { super(NoneFeatureConfiguration.CODEC); this.region = region; }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level(); var random = context.random();
        int x = context.origin().getX() & ~15, z = context.origin().getZ() & ~15;
        switch (region) {
            case "nether" -> {
                ArditeWorldgen.place(context, x, z);
                vein(context,x,z,"tiberium_ore",Blocks.NETHERRACK,15,32,128,10,34);
                vein(context,x,z,"prometheum_ore",Blocks.NETHERRACK,18,0,32,2,3);
                vein(context,x,z,"valyrium_ore",Blocks.NETHERRACK,10,0,128,2,3);
                if(random.nextFloat()<.15F) descend(level,random,x,z,"osram_ore",Blocks.LAVA,1,0,64);
            }
            case "end" -> {
                cube(level,random,x,z);
                // The original optional End Stone pockets are included, replacing air only.
                vein(context,x,z,Blocks.END_STONE.defaultBlockState(),Blocks.AIR,1,3,64,3,7);
                vein(context,x,z,"aurorium_ore",Blocks.END_STONE,10,32,48,2,3);
                vein(context,x,z,"palladium_ore",Blocks.END_STONE,10,48,64,2,3);
                for(int i=0;i<4;i++) {
                    BlockPos p=new BlockPos(x+random.nextInt(16),0,z+random.nextInt(16));
                    if(!level.isEmptyBlock(p)) continue;
                    while(p.getY()<64 && level.isEmptyBlock(p)) p=p.above();
                    if(level.getBlockState(p).is(Blocks.END_STONE)) {
                        BlockPos q=p.above(random.nextInt(4));
                        if(level.getBlockState(q).is(Blocks.END_STONE)) put(level,q,state("abyssum_ore"));
                    }
                }
            }
            default -> {
                meteor(level,random,x,z);
                descend(level,random,x,z,"basalt_block",Blocks.LAVA,12,level.getMinBuildHeight(),64);
                descend(level,random,x,z,"eezo_ore",Blocks.BEDROCK,3,level.getMinBuildHeight(),level.getMinBuildHeight()+10);
                stoneVariant(level,random,x,z,"karmesine_ore",Blocks.ANDESITE);
                stoneVariant(level,random,x,z,"ovium_ore",Blocks.DIORITE);
                stoneVariant(level,random,x,z,"jauxum_ore",Blocks.GRANITE);
                var biome=level.getBiome(new BlockPos(x+8,64,z+8));
                var key=biome.unwrapKey().orElseThrow().location();
                boolean desert=key.getPath().contains("desert");
                if(desert||biome.is(BiomeTags.IS_MOUNTAIN)||biome.is(BiomeTags.IS_HILL)) {
                    vein(context,x,z,"vibranium_ore",Blocks.STONE,8,0,64,2,5);
                }
                if(desert||biome.is(BiomeTags.IS_OCEAN)||biome.is(BiomeTags.IS_BEACH)) {
                    vein(context,x,z,"dilithium_ore",Blocks.STONE,12,0,64,2,7);
                }
                if(random.nextFloat()<.15F) vein(context,x,z,"vibranium_ore",Blocks.STONE,1,0,128,1,4);
            }
        }
        return true;
    }
    private static BlockState state(String name) { return TaigaContent.block(name).defaultBlockState(); }
    private static void put(WorldGenLevel level, BlockPos pos, BlockState state) {
        if(!level.isOutsideBuildHeight(pos) && level.ensureCanWrite(pos)) level.setBlock(pos,state,2);
    }
    private static void vein(FeaturePlaceContext<?> c,int x,int z,String name,Block host,int count,int min,int max,int minSize,int maxSize) {
        vein(c,x,z,state(name),host,count,min,max,minSize,maxSize);
    }
    private static void vein(FeaturePlaceContext<?> c,int x,int z,BlockState result,Block host,int count,int min,int max,int minSize,int maxSize) {
        int lo=Math.max(min,c.level().getMinBuildHeight()), hi=Math.min(max,c.level().getMaxBuildHeight());
        if(hi<=lo)return;
        int size=minSize+c.random().nextInt(maxSize-minSize+1);
        var config=new OreConfiguration(new BlockMatchTest(host),result,size);
        for(int i=0;i<count;i++) {
            BlockPos pos=new BlockPos(x+c.random().nextInt(16),lo+c.random().nextInt(hi-lo),z+c.random().nextInt(16));
            Feature.ORE.place(config,c.level(),c.chunkGenerator(),c.random(),pos);
        }
    }
    private static void descend(WorldGenLevel level,RandomSource random,int x,int z,String name,Block target,int count,int min,int max) {
        int low=Math.max(min,level.getMinBuildHeight()),high=Math.min(max,level.getMaxBuildHeight()-2);
        for(int i=0;i<count;i++) {
            BlockPos p=new BlockPos(x+random.nextInt(16),high,z+random.nextInt(16));
            if(level.getBlockState(p).is(target)&&level.getBlockState(p.above()).is(target))continue;
            if(level.getBlockState(p).is(target))put(level,p,state(name));
            while(p.getY()>low&&!level.getBlockState(p.below()).is(target))p=p.below();
            if(p.getY()>low&&level.getBlockState(p.below()).is(target))put(level,p.below(),state(name));
        }
    }
    private static void stoneVariant(WorldGenLevel level,RandomSource r,int x,int z,String name,Block host) {
        for(int i=0;i<4;i++) {
            int px=x+r.nextInt(16),pz=z+r.nextInt(16);
            BlockPos p=new BlockPos(px,32+r.nextInt(64),pz);
            if(level.getBlockState(p).is(host))put(level,p,state(name));
            else if(!level.getBlockState(p).is(Blocks.STONE)) {
                for(int y=p.getY()-1;y>=Math.max(0,level.getMinBuildHeight());y--) {
                    p=new BlockPos(px,y,pz);if(level.getBlockState(p).is(host)){put(level,p,state(name));break;}
                }
            }
            p=new BlockPos(px,r.nextInt(32),pz);
            if(level.getBlockState(p).is(host))put(level,p,state(name));
            else if(!level.getBlockState(p).is(Blocks.STONE)) {
                for(int y=p.getY()+1;y<=96&&y<level.getMaxBuildHeight();y++) {
                    p=new BlockPos(px,y,pz);if(level.getBlockState(p).is(host)){put(level,p,state(name));break;}
                }
            }
        }
    }
    private static void cube(WorldGenLevel level,RandomSource r,int x,int z) {
        if(r.nextFloat()>=.02F)return;
        int outer=1+r.nextInt(3),inner=r.nextInt(2);
        BlockPos center=new BlockPos(x+r.nextInt(16),r.nextInt(97),z+r.nextInt(16));
        // Check each destination, correcting the legacy check against only the center position.
        for(int dx=-outer;dx<=outer;dx++)for(int dy=-outer;dy<=outer;dy++)for(int dz=-outer;dz<=outer;dz++) {
            BlockPos p=center.offset(dx,dy,dz);
            if(level.isEmptyBlock(p))put(level,p,state(Math.abs(dx)<=inner&&Math.abs(dy)<=inner&&Math.abs(dz)<=inner?"uru_ore":"obsidiorite_block"));
        }
    }
    private static void meteor(WorldGenLevel level,RandomSource r,int x,int z) {
        if(r.nextFloat()>=.06F)return;
        int radius=1+r.nextInt(5);
        BlockPos center=new BlockPos(x+r.nextInt(16),16+r.nextInt(97),z+r.nextInt(16));
        while(center.getY()>16&&level.isEmptyBlock(center)&&level.isEmptyBlock(center.below()))center=center.below();
        BlockState surface=level.getBlockState(center.below());
        if(!(surface.is(BlockTags.DIRT)||surface.is(BlockTags.SAND)||surface.is(BlockTags.BASE_STONE_OVERWORLD)
            ||surface.is(Blocks.GRAVEL)||surface.is(Blocks.COBBLESTONE)||surface.is(Blocks.SANDSTONE)))return;
        center=center.below(r.nextInt(radius*2)+radius+1);
        int core=radius>3?r.nextInt(radius-1):1;
        for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++)for(int dz=-radius;dz<=radius;dz++) {
            int distance=dx*dx+dy*dy+dz*dz;
            if(distance>radius*radius)continue;
            BlockPos p=center.offset(dx,dy,dz);
            if(level.getBlockState(p).is(Blocks.BEDROCK))continue;
            put(level,p,state(distance<=core*core?"duranite_ore":"meteorite_block"));
        }
    }
}
