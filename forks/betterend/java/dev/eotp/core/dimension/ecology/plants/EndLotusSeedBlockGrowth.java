package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
final class EndLotusSeedBlockGrowth {
    public void grow(WorldGenLevel world, RandomSource random, BlockPos pos) {
        if (canGrow(world, pos)) {
            BlockState startLeaf = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/end_lotus_stem")).defaultBlockState().setValue(PlantStates.LEAF, true);
            BlockState roots = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/end_lotus_stem")).defaultBlockState()
                                                       .setValue(BlocksHelper.SHAPE, "bottom")
                                                       .setValue(BlockStateProperties.WATERLOGGED, true);
            BlockState stem = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/end_lotus_stem")).defaultBlockState();
            BlockState flower = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/end_lotus_flower")).defaultBlockState();

            BlocksHelper.setWithoutUpdate(world, pos, roots);
            MutableBlockPos bpos = new MutableBlockPos().set(pos);
            bpos.setY(bpos.getY() + 1);
            while (world.getFluidState(bpos).isSource()) {
                BlocksHelper.setWithoutUpdate(world, bpos, stem.setValue(BlockStateProperties.WATERLOGGED, true));
                bpos.setY(bpos.getY() + 1);
            }

            int height = random.nextBoolean() ? 0 : random.nextBoolean() ? 1 : random.nextBoolean() ? 1 : -1;
            String shape = (height == 0) ? "top" : "middle";
            Direction dir = BlocksHelper.HORIZONTAL[random.nextInt(4)];
            BlockPos leafCenter = bpos.immutable().relative(dir);
            if (hasLeaf(world, leafCenter)) {
                generateLeaf(world, leafCenter);
                BlocksHelper.setWithoutUpdate(
                        world,
                        bpos,
                        startLeaf.setValue(BlocksHelper.SHAPE, shape).setValue(BlockStateProperties.FACING, dir)
                );
            } else {
                BlocksHelper.setWithoutUpdate(world, bpos, stem.setValue(BlocksHelper.SHAPE, shape));
            }

            bpos.setY(bpos.getY() + 1);
            for (int i = 1; i <= height; i++) {
                if (!world.isEmptyBlock(bpos)) {
                    bpos.setY(bpos.getY() - 1);
                    BlocksHelper.setWithoutUpdate(world, bpos, flower);
                    bpos.setY(bpos.getY() - 1);
                    stem = world.getBlockState(bpos);
                    BlocksHelper.setWithoutUpdate(world, bpos, stem.setValue(BlocksHelper.SHAPE, "top"));
                    return;
                }
                BlocksHelper.setWithoutUpdate(world, bpos, stem);
                bpos.setY(bpos.getY() + 1);
            }

            if (!world.isEmptyBlock(bpos) || height < 0) {
                bpos.setY(bpos.getY() - 1);
            }

            BlocksHelper.setWithoutUpdate(world, bpos, flower);
            bpos.setY(bpos.getY() - 1);
            stem = world.getBlockState(bpos);
            if (!stem.is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/end_lotus_stem")))) {
                stem = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/end_lotus_stem")).defaultBlockState();
                if (!world.getBlockState(bpos.north()).getFluidState().isEmpty()) {
                    stem = stem.setValue(BlockStateProperties.WATERLOGGED, true);
                }
            }

            if (world.getBlockState(bpos.relative(dir)).is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/end_lotus_leaf")))) {
                stem = stem.setValue(PlantStates.LEAF, true).setValue(BlockStateProperties.FACING, dir);
            }

            BlocksHelper.setWithoutUpdate(world, bpos, stem.setValue(BlocksHelper.SHAPE, "top"));
        }
    }

    private boolean canGrow(WorldGenLevel world, BlockPos pos) {
        MutableBlockPos bpos = new MutableBlockPos();
        bpos.set(pos);
        while (world.getBlockState(bpos).getFluidState().getType().equals(Fluids.WATER.getSource())) {
            bpos.setY(bpos.getY() + 1);
        }
        return world.isEmptyBlock(bpos) && world.isEmptyBlock(bpos.above());
    }

    private void generateLeaf(WorldGenLevel world, BlockPos pos) {
        MutableBlockPos p = new MutableBlockPos();
        BlockState leaf = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/end_lotus_leaf")).defaultBlockState();
        BlocksHelper.setWithoutUpdate(world, pos, leaf.setValue(BlocksHelper.SHAPE, "bottom"));
        for (Direction move : BlocksHelper.HORIZONTAL) {
            BlocksHelper.setWithoutUpdate(
                    world,
                    p.set(pos).move(move),
                    leaf.setValue(BlockStateProperties.HORIZONTAL_FACING, move)
                        .setValue(BlocksHelper.SHAPE, "middle")
            );
        }
        for (int i = 0; i < 4; i++) {
            Direction d1 = BlocksHelper.HORIZONTAL[i];
            Direction d2 = BlocksHelper.HORIZONTAL[(i + 1) & 3];
            BlocksHelper.setWithoutUpdate(
                    world,
                    p.set(pos).move(d1).move(d2),
                    leaf.setValue(BlockStateProperties.HORIZONTAL_FACING, d1)
                        .setValue(BlocksHelper.SHAPE, "top")
            );
        }
    }

    private boolean hasLeaf(WorldGenLevel world, BlockPos pos) {
        MutableBlockPos p = new MutableBlockPos();
        p.setY(pos.getY());
        int count = 0;
        for (int x = -1; x < 2; x++) {
            p.setX(pos.getX() + x);
            for (int z = -1; z < 2; z++) {
                p.setZ(pos.getZ() + z);
                if (world.isEmptyBlock(p) && !world.getFluidState(p.below()).isEmpty()) count++;
            }
        }
        return count == 9;
    }
}
