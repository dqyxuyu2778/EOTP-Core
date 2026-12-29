package dev.eotp.core.integration.fruit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;

/** Keep vanilla snow, bonemeal, lighting and spread cadence, with a shared soil and biome-specific regrowth. */
final class OrchardGrass extends GrassBlock {
    OrchardGrass(Properties properties) { super(properties); }
    private static boolean survives(ServerLevel level, BlockPos pos, BlockState grass) {
        var up = pos.above();
        var cap = level.getBlockState(up);
        if (cap.is(Blocks.SNOW) && cap.getValue(SnowLayerBlock.LAYERS)==1) return true;
        return cap.getFluidState().getAmount()!=8 && LightEngine.getLightBlockInto(level,grass,pos,cap,up,
                Direction.UP,cap.getLightBlock(level,up)) < level.getMaxLightLevel();
    }
    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isAreaLoaded(pos,1)) return;
        if (!survives(level,pos,state)) {
            level.setBlockAndUpdate(pos,FruitRealm.SOIL.get().defaultBlockState());
            return;
        }
        if (!level.isAreaLoaded(pos,3) || level.getMaxLocalRawBrightness(pos.above())<9) return;
        for (int i=0;i<4;i++) {
            var below=pos.offset(random.nextInt(3)-1, random.nextInt(5)-3, random.nextInt(3)-1);
            if (!level.getBlockState(below).is(FruitRealm.SOIL.get()) || !survives(level,below,defaultBlockState())
                    || level.getFluidState(below.above()).is(FluidTags.WATER)) continue;
            level.setBlockAndUpdate(below,FruitRealm.turf(level,below,this).defaultBlockState().setValue(SNOWY,level.getBlockState(below.above()).is(Blocks.SNOW)));
        }
    }
}
