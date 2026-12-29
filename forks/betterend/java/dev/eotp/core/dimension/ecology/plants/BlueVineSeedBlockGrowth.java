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
import net.minecraft.world.level.material.MapColor;
final class BlueVineSeedBlockGrowth {
    public void growAdult(WorldGenLevel world, RandomSource random, BlockPos pos) {
        int height = MHelper.randRange(2, 5, random);
        int h = BlocksHelper.upRay(world, pos, height + 2);
        if (h < height + 1) {
            return;
        }
        BlocksHelper.setWithoutUpdate(
                world,
                pos,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/blue_vine")).defaultBlockState()
                                   .setValue(BlocksHelper.SHAPE, "bottom")
        );
        for (int i = 1; i < height; i++) {
            BlocksHelper.setWithoutUpdate(
                    world,
                    pos.above(i),
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/blue_vine")).defaultBlockState()
                                       .setValue(BlocksHelper.SHAPE, "middle")
            );
        }
        BlocksHelper.setWithoutUpdate(
                world,
                pos.above(height),
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/blue_vine")).defaultBlockState()
                                   .setValue(BlocksHelper.SHAPE, "top")
        );
        placeLantern(world, pos.above(height + 1));
    }

    private void placeLantern(WorldGenLevel world, BlockPos pos) {
        BlocksHelper.setWithoutUpdate(
                world,
                pos,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/blue_vine_lantern")).defaultBlockState().setValue(BlocksHelper.NATURAL, true)
        );
        for (Direction dir : BlocksHelper.HORIZONTAL) {
            BlockPos p = pos.relative(dir);
            if (world.isEmptyBlock(p)) {
                BlocksHelper.setWithoutUpdate(
                        world,
                        p,
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/blue_vine_fur")).defaultBlockState().setValue(BlockStateProperties.FACING, dir)
                );
            }
        }
        if (world.isEmptyBlock(pos.above())) {
            BlocksHelper.setWithoutUpdate(
                    world,
                    pos.above(),
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/blue_vine_fur")).defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP)
            );
        }
    }
}
