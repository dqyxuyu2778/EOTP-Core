package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import dev.eotp.core.dimension.ecology.BlocksHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class SilkMothNestFeature extends DefaultFeature {
    private boolean canGenerate(WorldGenLevel world, BlockPos pos) {
        BlockState state = world.getBlockState(pos.above());
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)) {
            state = world.getBlockState(pos);
            if ((state.isAir() || state.is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/tenanea_outer_leaves")))) && world.isEmptyBlock(pos.below())) {
                for (Direction dir : BlocksHelper.HORIZONTAL) {
                    return !world.getBlockState(pos.below().relative(dir)).blocksMotion();
                }
            }
        }
        return false;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featureConfig) {
        final MutableBlockPos POS = new MutableBlockPos();
        final RandomSource random = featureConfig.random();
        final BlockPos center = featureConfig.origin();
        final WorldGenLevel world = featureConfig.level();
        int maxY = world.getHeight(Heightmap.Types.WORLD_SURFACE, center.getX(), center.getZ());
        int minY = BlocksHelper.upRay(world, new BlockPos(center.getX(), 0, center.getZ()), maxY);
        POS.set(center);
        for (int y = maxY; y > minY; y--) {
            POS.setY(y);
            if (canGenerate(world, POS)) {
                Direction dir = BlocksHelper.HORIZONTAL[random.nextInt(4)];
                BlocksHelper.setWithoutUpdate(
                        world,
                        POS,
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/silk_moth_nest")).defaultBlockState()
                                                .setValue(BlockStateProperties.HORIZONTAL_FACING, dir)
                                                .setValue(TerrainContext.ACTIVE, false)
                );
                POS.setY(y - 1);
                BlocksHelper.setWithoutUpdate(
                        world,
                        POS,
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/silk_moth_nest")).defaultBlockState()
                                                .setValue(BlockStateProperties.HORIZONTAL_FACING, dir)
                );
                return true;
            }
        }
        return false;
    }
}
