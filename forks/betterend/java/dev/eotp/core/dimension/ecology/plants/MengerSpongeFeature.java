package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import dev.eotp.core.dimension.ecology.BlocksHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;

public class MengerSpongeFeature extends UnderwaterPlantScatter<ScatterFeatureConfig> {
    public MengerSpongeFeature() {
        super(ScatterFeatureConfig.CODEC);
    }

    @Override
    public void generate(ScatterFeatureConfig cfg, WorldGenLevel world, RandomSource random, BlockPos blockPos) {
        BlocksHelper.setWithoutUpdate(world, blockPos, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/basic/menger_sponge_wet")));
        if (random.nextBoolean()) {
            for (Direction dir : net.minecraft.core.Direction.values()) {
                BlockPos pos = blockPos.relative(dir);
                if (canReplace(world.getBlockState(pos))) {
                    BlocksHelper.setWithoutUpdate(world, pos, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/basic/menger_sponge_wet")));
                }
            }
        }
    }

    private boolean canReplace(BlockState state) {
        if (state.is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/end_lotus_stem")))) {
            return false;
        }
        return !state.getFluidState().isEmpty() || state.canBeReplaced();
    }
}
