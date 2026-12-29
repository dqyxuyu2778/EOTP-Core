package dev.eotp.core.dimension.eden.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.EnumMap;

public final class GraviliteAttachment extends Block {
    private final EnumMap<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public GraviliteAttachment(int height, int inset, Properties properties) {
        super(properties.noOcclusion().lightLevel(state -> 15));
        int edge = 16 - inset;
        shapes.put(Direction.UP, box(inset, 0, inset, edge, height, edge));
        shapes.put(Direction.DOWN, box(inset, 16 - height, inset, edge, 16, edge));
        shapes.put(Direction.SOUTH, box(inset, inset, 0, edge, edge, height));
        shapes.put(Direction.NORTH, box(inset, inset, 16 - height, edge, edge, 16));
        shapes.put(Direction.EAST, box(0, inset, inset, height, edge, edge));
        shapes.put(Direction.WEST, box(16 - height, inset, inset, 16, edge, edge));
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction direction : context.getNearestLookingDirections()) {
            BlockState state = defaultBlockState().setValue(BlockStateProperties.FACING, direction.getOpposite());
            if (state.canSurvive(context.getLevel(), context.getClickedPos())) return state;
        }
        return null;
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(BlockStateProperties.FACING);
        BlockPos support = pos.relative(facing.getOpposite());
        return canSupportCenter(level, support, facing) || level.getBlockState(support).is(BlockTags.LEAVES);
    }

    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.FACING, rotation.rotate(state.getValue(BlockStateProperties.FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.FACING)));
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(BlockStateProperties.FACING));
    }
}
