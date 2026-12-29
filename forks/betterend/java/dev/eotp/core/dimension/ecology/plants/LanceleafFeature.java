package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;

public class LanceleafFeature extends ScatterFeature<ScatterFeatureConfig> {
    public LanceleafFeature() {
        super(ScatterFeatureConfig.CODEC);
    }

    @Override
    public boolean canGenerate(
            ScatterFeatureConfig cfg,
            WorldGenLevel world,
            RandomSource random,
            BlockPos center,
            BlockPos blockPos,
            float radius
    ) {
        //noinspection deprecation
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/lanceleaf_seed")).defaultBlockState().canSurvive(world, blockPos);
    }

    @Override
    public void generate(ScatterFeatureConfig cfg, WorldGenLevel world, RandomSource random, BlockPos blockPos) {
        LanceleafSeedBlockGrowth seed = new LanceleafSeedBlockGrowth();
        seed.growAdult(world, random, blockPos);
    }

    @Override
    protected int getChance() {
        return 5;
    }
}
