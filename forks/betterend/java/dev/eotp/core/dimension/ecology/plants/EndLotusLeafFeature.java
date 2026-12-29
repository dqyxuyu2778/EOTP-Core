package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import dev.eotp.core.dimension.ecology.BlocksHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class EndLotusLeafFeature extends ScatterFeature<ScatterFeatureConfig> {
    public EndLotusLeafFeature() {
        super(ScatterFeatureConfig.CODEC);
    }

    @Override
    public void generate(ScatterFeatureConfig cfg, WorldGenLevel world, RandomSource random, BlockPos blockPos) {
        if (world instanceof WorldGenRegion region
                && (!region.hasChunk((blockPos.getX() - 1) >> 4, (blockPos.getZ() - 1) >> 4)
                || !region.hasChunk((blockPos.getX() + 1) >> 4, (blockPos.getZ() + 1) >> 4))) {
            return;
        }
        if (canGenerate(world, blockPos)) {
            generateLeaf(world, blockPos);
        }
    }

    @Override
    protected int getChance() {
        return 15;
    }

    @Override
    protected BlockPos getCenterGround(ScatterFeatureConfig cfg, WorldGenLevel world, BlockPos pos) {
        return DefaultFeature.getPosOnSurface(world, pos);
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

    private boolean canGenerate(WorldGenLevel world, BlockPos pos) {
        MutableBlockPos p = new MutableBlockPos();
        p.setY(pos.getY());
        int count = 0;
        for (int x = -1; x < 2; x++) {
            p.setX(pos.getX() + x);
            for (int z = -1; z < 2; z++) {
                p.setZ(pos.getZ() + z);
                if (world.isEmptyBlock(p) && world.getBlockState(p.below()).is(Blocks.WATER)) count++;
            }
        }
        return count == 9;
    }

    @Override
    public boolean canGenerate(
            ScatterFeatureConfig cfg,
            WorldGenLevel world,
            RandomSource random,
            BlockPos center,
            BlockPos blockPos,
            float radius
    ) {
        return world.isEmptyBlock(blockPos) && world.getBlockState(blockPos.below()).is(Blocks.WATER);
    }
}
