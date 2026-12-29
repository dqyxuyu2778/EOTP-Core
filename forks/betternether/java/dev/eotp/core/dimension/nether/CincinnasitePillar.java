package dev.eotp.core.dimension.nether;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

final class CincinnasitePillar extends Block {
    enum Shape implements StringRepresentable {
        SMALL, BOTTOM, MIDDLE, TOP;
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    static final EnumProperty<Shape> SHAPE = EnumProperty.create("shape", Shape.class);
    CincinnasitePillar() {
        super(NetherTempleBlocks.metal());
        registerDefaultState(defaultBlockState().setValue(SHAPE, Shape.SMALL));
    }
    private Shape segment(BlockGetter level, BlockPos pos) {
        boolean above = level.getBlockState(pos.above()).is(this);
        boolean below = level.getBlockState(pos.below()).is(this);
        if (above) return below ? Shape.MIDDLE : Shape.BOTTOM;
        return below ? Shape.TOP : Shape.SMALL;
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(SHAPE, segment(ctx.getLevel(), ctx.getClickedPos()));
    }
    @Override protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor,
                                               LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return dir.getAxis().isVertical() ? state.setValue(SHAPE, segment(level, pos)) : state;
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(SHAPE);
    }
}
