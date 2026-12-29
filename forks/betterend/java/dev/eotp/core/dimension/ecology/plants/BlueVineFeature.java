package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.eden.MHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;

public class BlueVineFeature extends ScatterFeature<ScatterFeatureConfig> {
    private boolean small;

    public BlueVineFeature() {
        super(ScatterFeatureConfig.CODEC);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canGenerate(
            ScatterFeatureConfig cfg,
            WorldGenLevel world,
            RandomSource random,
            BlockPos center,
            BlockPos blockPos,
            float radius
    ) {
        float d = MHelper.length(
                center.getX() - blockPos.getX(),
                center.getZ() - blockPos.getZ()
        ) / radius * 0.6F + random.nextFloat() * 0.4F;
        small = d > 0.5F;
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/blue_vine_seed")).defaultBlockState().canSurvive(world, blockPos);
    }

    @Override
    public void generate(ScatterFeatureConfig cfg, WorldGenLevel world, RandomSource random, BlockPos blockPos) {
        if (small) {
            BlocksHelper.setWithoutUpdate(
                    world,
                    blockPos,
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/blue_vine_seed")).defaultBlockState().setValue(BlockStateProperties.AGE_3, random.nextInt(4))
            );
        } else {
            BlueVineSeedBlockGrowth seed = new BlueVineSeedBlockGrowth();
            seed.growAdult(world, random, blockPos);
        }
    }
}
