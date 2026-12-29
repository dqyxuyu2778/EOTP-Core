package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import dev.eotp.core.dimension.ecology.BlocksHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class CavePumpkinFeature extends DefaultFeature {
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featureConfig) {
        final RandomSource random = featureConfig.random();
        final BlockPos pos = featureConfig.origin();
        final WorldGenLevel world = featureConfig.level();
        if (!world.getBlockState(pos.above())
                  .is(BlocksHelper.END_STONES) || !world.isEmptyBlock(pos) || !world.isEmptyBlock(
                pos.below())) {
            return false;
        }

        int age = random.nextInt(4);
        BlocksHelper.setWithoutUpdate(
                world,
                pos,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/cave_pumpkin_seed")).defaultBlockState().setValue(BlockStateProperties.AGE_3, age)
        );
        if (age > 1) {
            BlocksHelper.setWithoutUpdate(
                    world,
                    pos.below(),
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/cave_pumpkin")).defaultBlockState().setValue(PlantStates.SMALL, age < 3)
            );
        }

        return true;
    }
}
