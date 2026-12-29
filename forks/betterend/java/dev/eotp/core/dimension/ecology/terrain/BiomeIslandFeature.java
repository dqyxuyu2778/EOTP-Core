package dev.eotp.core.dimension.ecology.terrain;

import dev.eotp.core.dimension.ecology.DefaultFeature;
import dev.eotp.core.dimension.ecology.sdf.SDF;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFDisplacement;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFTranslate;
import dev.eotp.core.dimension.ecology.sdf.primitive.SDFCappedCone;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.eden.OpenSimplexNoise;


import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class BiomeIslandFeature extends DefaultFeature {
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featureConfig) {
        final BlockPos pos = featureConfig.origin();
        final WorldGenLevel world = featureConfig.level();
        int distance = BlocksHelper.downRay(world, pos, 10) + 1;
        BlockPos surface = pos.below(distance);
        boolean submerged = !world.getFluidState(pos.below(distance - 1)).isEmpty();
        BlockState topBlock = (submerged ? Blocks.GRAVEL : Blocks.GRASS_BLOCK).defaultBlockState();
        BlockState underBlock = submerged ? Blocks.STONE.defaultBlockState() :
                dev.eotp.core.dimension.ecology.TerrainContext.under(world,surface);
        createSDFIsland(pos, new OpenSimplexNoise(world.getSeed()), topBlock, underBlock).fillRecursive(world,pos.below());
        return true;
    }

    private static SDF createSDFIsland(BlockPos center, OpenSimplexNoise simplexNoise, BlockState topBlock, BlockState underBlock) {
        SDF sdfCone = new SDFCappedCone().setRadius1(0).setRadius2(6).setHeight(4).setBlock(pos -> {
            if (pos.getY() > center.getY()) return AIR;
            if (pos.getY() == center.getY()) return topBlock;
            return underBlock;
        });
        sdfCone = new SDFTranslate().setTranslate(0, -2, 0).setSource(sdfCone);
        sdfCone = new SDFDisplacement().setFunction(pos -> {
                                           float deltaX = Math.abs(pos.x());
                                           float deltaY = Math.abs(pos.y());
                                           float deltaZ = Math.abs(pos.z());
                                           if (deltaY < 2.0f && (deltaX < 3.0f || deltaZ < 3.0F)) return 0.0f;
                                           return (float) simplexNoise.eval(center.getX() + pos.x(), center.getY() + pos.y(), center.getZ() + pos.z());
                                       })
                                       .setSource(sdfCone)
                                       .setReplaceFunction(state -> !state.getFluidState().isEmpty() || state.canBeReplaced());
        return sdfCone;
    }

}
