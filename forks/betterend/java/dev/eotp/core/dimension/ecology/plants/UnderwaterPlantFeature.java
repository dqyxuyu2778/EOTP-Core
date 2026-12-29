package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import dev.eotp.core.dimension.ecology.BlocksHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;

public class UnderwaterPlantFeature extends UnderwaterPlantScatter<SinglePlantFeatureConfig> {
    private BlockState plant;

    public UnderwaterPlantFeature() {
        super(SinglePlantFeatureConfig.CODEC);

    }

    @Override
    public boolean canGenerate(
            SinglePlantFeatureConfig cfg,
            WorldGenLevel world,
            RandomSource random,
            BlockPos center,
            BlockPos blockPos,
            float radius
    ) {
        plant = cfg.getPlantState(random, blockPos);
        //noinspection deprecation
        return super.canSpawn(cfg, world, blockPos) && plant.canSurvive(world, blockPos);
    }

    @Override
    public void generate(SinglePlantFeatureConfig cfg, WorldGenLevel world, RandomSource random, BlockPos blockPos) {
        if (plant.hasProperty(PlantStates.TOP) && plant.hasProperty(PlantStates.ROTATION)) {
            int rot = random.nextInt(4);
            BlockState state = plant.setValue(PlantStates.ROTATION, rot);
            BlocksHelper.setWithoutUpdate(world, blockPos, state);
            BlocksHelper.setWithoutUpdate(world, blockPos.above(), state.setValue(PlantStates.TOP, true));
        } else {
            BlocksHelper.setWithoutUpdate(world, blockPos, plant);
        }
    }
}
