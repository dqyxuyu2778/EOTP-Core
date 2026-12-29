package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;

public class EndLilyFeature extends UnderwaterPlantScatter<ScatterFeatureConfig> {
    public EndLilyFeature() {
        super(ScatterFeatureConfig.CODEC);
    }

    @Override
    public void generate(ScatterFeatureConfig cfg, WorldGenLevel world, RandomSource random, BlockPos blockPos) {
        EndLilySeedBlockGrowth seed = new EndLilySeedBlockGrowth();
        seed.grow(world, random, blockPos);
    }

    @Override
    protected int getChance() {
        return 15;
    }
}
