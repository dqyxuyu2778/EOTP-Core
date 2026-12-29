package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.eden.MHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class FilaluxFeature extends SkyScatterFeature {
    @Override
    public void generate(ScatterFeatureConfig cfg, WorldGenLevel world, RandomSource random, BlockPos blockPos) {
        BlockState vine = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/filalux")).defaultBlockState();
        BlockState wings = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/filalux_wings")).defaultBlockState();
        BlocksHelper.setWithoutUpdate(world, blockPos, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/filalux_lantern")));
        BlocksHelper.setWithoutUpdate(
                world,
                blockPos.above(),
                wings.setValue(BlockStateProperties.FACING, Direction.UP)
        );
        for (Direction dir : BlocksHelper.HORIZONTAL) {
            BlocksHelper.setWithoutUpdate(
                    world,
                    blockPos.relative(dir),
                    wings.setValue(BlockStateProperties.FACING, dir)
            );
        }
        int length = MHelper.randRange(1, 3, random);
        for (int i = 1; i <= length; i++) {
            String shape = length > 1 ? "top" : "bottom";
            if (i > 1) {
                shape = i == length ? "bottom" : "middle";
            }
            BlocksHelper.setWithoutUpdate(world, blockPos.below(i), vine.setValue(BlocksHelper.SHAPE, shape));
        }
    }
}
