package dev.eotp.core.dimension.nether;
import net.minecraft.world.level.block.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BlockRubeusCone extends Block {
    private static final VoxelShape SHAPE = box(3, 3, 3, 13, 16, 13);

    public BlockRubeusCone() {
        super(Properties.ofFullCopy(Blocks.WARPED_STEM).mapColor(MapColor.COLOR_CYAN).strength(0.5f).lightLevel(s -> 15).noOcclusion());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState support = world.getBlockState(above);
        return support.is(BlockTags.LEAVES) || support.isFaceSturdy(world, above, Direction.DOWN);
    }

    @Override
    public BlockState updateShape(
            BlockState state,
            Direction facing,
            BlockState neighborState,
            LevelAccessor world,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        if (canSurvive(state, world, pos))
            return state;
        else
            return Blocks.AIR.defaultBlockState();
    }
}
