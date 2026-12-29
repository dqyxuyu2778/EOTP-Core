package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.LevelReader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.MapColor;

public class EndWallPlantBlock extends BaseWallPlantBlock {
    public EndWallPlantBlock(MapColor color) {
        super(Properties.ofFullCopy(Blocks.FERN).mapColor(color));
    }

    public EndWallPlantBlock(MapColor color, int light) {
        super(Properties.ofFullCopy(Blocks.FERN).mapColor(color).lightLevel((bs) -> light));
    }

    @Override
    public boolean isTerrain(BlockState state) {
        return state.getBlock() != NetherBlocksHelper.block("betterend:betterend/tenanea_outer_leaves")
                && state.getBlock() != NetherBlocksHelper.block("betterend:betterend/lucernia_outer_leaves");
    }

    @Override
    public boolean isSupport(LevelReader world, BlockPos pos, BlockState state, Direction direction) {
        if (state.getBlock() == NetherBlocksHelper.block("betterend:betterend/tenanea_outer_leaves")
                || state.getBlock() == NetherBlocksHelper.block("betterend:betterend/lucernia_outer_leaves")) {
            return false;
        }
        return super.isSupport(world, pos, state, direction);
    }
}
