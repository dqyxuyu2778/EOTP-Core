package dev.eotp.core.dimension.nether;
import net.minecraft.world.level.block.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BlockWillowTrunk extends Block {
    public static final net.minecraft.world.level.block.state.properties.Property<String> SHAPE = dev.eotp.core.dimension.ecology.BlocksHelper.SHAPE;
    private static final VoxelShape SHAPE_BOTTOM = box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape SHAPE_TOP = box(4, 0, 4, 12, 12, 12);

    public BlockWillowTrunk() {
        super(Properties.ofFullCopy(Blocks.WARPED_STEM).mapColor(MapColor.TERRACOTTA_RED).noOcclusion());
        this.registerDefaultState(getStateDefinition().any().setValue(SHAPE, "top"));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(SHAPE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return state.getValue(SHAPE).equals("top") ? SHAPE_TOP : SHAPE_BOTTOM;
    }
}
