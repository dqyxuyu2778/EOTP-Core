package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import dev.eotp.core.dimension.ecology.BlocksHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;

public class SinglePlantFeature extends ScatterFeature<SinglePlantFeatureConfig> {

    BlockState plant;

    public SinglePlantFeature() {
        super(SinglePlantFeatureConfig.CODEC);
    }

    @Override
    protected BlockPos getCenterGround(SinglePlantFeatureConfig cfg, WorldGenLevel world, BlockPos pos) {
        if (world.isEmptyBlock(pos) && world.getBlockState(pos.below()).is(BlocksHelper.END_STONES)) {
            return pos;
        }
        return cfg.rawHeightmap
                ? DefaultFeature.getPosOnSurfaceWG(world, pos)
                : DefaultFeature.getPosOnSurface(world, pos);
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
        this.plant = cfg.getPlantState(random, blockPos);
        //noinspection deprecation
        return plant.canSurvive(world, blockPos);
    }

    @Override
    public void generate(SinglePlantFeatureConfig cfg, WorldGenLevel world, RandomSource random, BlockPos blockPos) {
        if (this.plant.hasProperty(PlantStates.TOP) && plant.hasProperty(PlantStates.ROTATION)) {
            int rot = random.nextInt(4);
            BlockState state = this.plant.setValue(PlantStates.ROTATION, rot);
            BlocksHelper.setWithoutUpdate(world, blockPos, state);
            BlocksHelper.setWithoutUpdate(world, blockPos.above(), state.setValue(PlantStates.TOP, true));
        } else if (this.plant.hasProperty(BlockStateProperties.AGE_3) && net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(plant.getBlock()).getPath().endsWith("_seed")) {
            BlockState state = this.plant.setValue(BlockStateProperties.AGE_3, 3);
            BlocksHelper.setWithoutUpdate(world, blockPos, state);
        } else if (this.plant.hasProperty(BlockStateProperties.AGE_3)) {
            int age = random.nextInt(4);
            BlockState state = this.plant.setValue(BlockStateProperties.AGE_3, age);
            BlocksHelper.setWithoutUpdate(world, blockPos, state);
        } else {
            BlocksHelper.setWithoutUpdate(world, blockPos, this.plant);
        }
    }
}
