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
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
final class GlowingPillarSeedBlockGrowth {
    public void growAdult(WorldGenLevel world, RandomSource random, BlockPos pos) {
        int height = MHelper.randRange(1, 2, random);
        int h = BlocksHelper.upRay(world, pos, height + 2);
        if (h < height) {
            return;
        }

        MutableBlockPos mut = new MutableBlockPos().set(pos);
        BlockState roots = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/glowing_pillar_roots")).defaultBlockState();
        if (height < 2) {
            BlocksHelper.setWithoutUpdate(world, mut, roots.setValue(BlocksHelper.SHAPE, "middle"));
        } else {
            BlocksHelper.setWithoutUpdate(world, mut, roots.setValue(BlocksHelper.SHAPE, "bottom"));
            mut.move(Direction.UP);
            BlocksHelper.setWithoutUpdate(world, mut, roots.setValue(BlocksHelper.SHAPE, "top"));
        }
        mut.move(Direction.UP);
        BlocksHelper.setWithoutUpdate(
                world,
                mut,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/glowing_pillar_luminophor")).defaultBlockState().setValue(BlocksHelper.NATURAL, true)
        );
        for (Direction dir : net.minecraft.core.Direction.values()) {
            pos = mut.relative(dir);
            if (world.isEmptyBlock(pos)) {
                BlocksHelper.setWithoutUpdate(
                        world,
                        pos,
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/glowing_pillar_leaves")).defaultBlockState().setValue(BlockStateProperties.FACING, dir)
                );
            }
        }
        mut.move(Direction.UP);
        if (world.isEmptyBlock(mut)) {
            BlocksHelper.setWithoutUpdate(
                    world,
                    mut,
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/glowing_pillar_leaves")).defaultBlockState()
                                                   .setValue(BlockStateProperties.FACING, Direction.UP)
            );
        }
    }
}
