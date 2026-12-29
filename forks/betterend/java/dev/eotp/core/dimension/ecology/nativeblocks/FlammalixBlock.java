package dev.eotp.core.dimension.ecology.nativeblocks;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FlammalixBlock extends BasePlantBlock {
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 14, 14);

    public FlammalixBlock() {
        super(Properties.ofFullCopy(Blocks.FERN).offsetType(OffsetType.NONE).mapColor(MapColor.COLOR_ORANGE).lightLevel((bs) -> 12));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return SHAPE;
    }

    @Override
    public boolean isTerrain(BlockState state) {
        return state.is(NetherBlocksHelper.block("betterend:betterend/pallidium_full")) || state.is(NetherBlocksHelper.block("betterend:betterend/pallidium_heavy")) || state.is(NetherBlocksHelper.block("betterend:betterend/pallidium_thin")) || state.is(NetherBlocksHelper.block("betterend:betterend/pallidium_tiny"));
    }
}
