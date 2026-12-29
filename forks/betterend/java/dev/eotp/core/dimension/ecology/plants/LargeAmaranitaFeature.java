package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.eden.MHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class LargeAmaranitaFeature extends DefaultFeature {
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featureConfig) {
        final RandomSource random = featureConfig.random();
        final BlockPos pos = featureConfig.origin();
        final WorldGenLevel world = featureConfig.level();
        if (!world.getBlockState(pos.below()).is(BlocksHelper.END_STONES)) return false;

        MutableBlockPos mut = new MutableBlockPos().set(pos);
        int height = MHelper.randRange(2, 3, random);
        for (int i = 1; i < height; i++) {
            mut.setY(mut.getY() + 1);
            if (!world.isEmptyBlock(mut)) {
                return false;
            }
        }
        mut.set(pos);

        BlockState state = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/large_amaranita_mushroom")).defaultBlockState();
        BlocksHelper.setWithoutUpdate(world, mut, state.setValue(BlocksHelper.SHAPE, "bottom"));
        if (height > 2) {
            BlocksHelper.setWithoutUpdate(
                    world,
                    mut.move(Direction.UP),
                    state.setValue(BlocksHelper.SHAPE, "middle")
            );
        }
        BlocksHelper.setWithoutUpdate(
                world,
                mut.move(Direction.UP),
                state.setValue(BlocksHelper.SHAPE, "top")
        );

        return true;
    }
}
