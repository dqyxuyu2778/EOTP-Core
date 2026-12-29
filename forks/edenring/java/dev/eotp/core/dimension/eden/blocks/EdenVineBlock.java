package dev.eotp.core.dimension.eden.blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.EnumProperty;
public final class EdenVineBlock extends Block implements BonemealableBlock {
    public enum Segment implements StringRepresentable {
        TOP, MIDDLE, BOTTOM;
        public String getSerializedName() {return name().toLowerCase(java.util.Locale.ROOT);}
    }
    public static final EnumProperty<Segment> SEGMENT = EnumProperty.create("shape", Segment.class);
    public EdenVineBlock() {
        super(Properties.ofFullCopy(Blocks.WEEPING_VINES).noCollission());
        registerDefaultState(defaultBlockState().setValue(SEGMENT, Segment.BOTTOM));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {builder.add(SEGMENT);}
    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        var above = level.getBlockState(pos.above());
        return above.is(this) || above.is(BlockTags.LEAVES) || above.isFaceSturdy(level, pos.above(), Direction.DOWN);
    }
    @Override public BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos next) {
        if (!canSurvive(state,level,pos)) return Blocks.AIR.defaultBlockState();
        return state.setValue(SEGMENT, !level.getBlockState(pos.below()).is(this) ? Segment.BOTTOM :
            level.getBlockState(pos.above()).is(this) ? Segment.MIDDLE : Segment.TOP);
    }
    private BlockPos end(LevelReader level, BlockPos pos) {
        while (pos.getY() > level.getMinBuildHeight() && level.getBlockState(pos).is(this)) pos=pos.below();
        return pos;
    }
    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {return canExtend(level, pos, end(level,pos));}
    @Override public boolean isBonemealSuccess(Level level, RandomSource rng, BlockPos pos, BlockState state) {return true;}
    private boolean canExtend(LevelReader level, BlockPos pos, BlockPos target) {
        if (level.isOutsideBuildHeight(target) || !level.isEmptyBlock(target)) return false;
        BlockPos top = pos;
        while (top.getY() - target.getY() < 32 && level.getBlockState(top.above()).is(this)) top = top.above();
        return top.getY() - target.getY() < 32;
    }
    @Override public void performBonemeal(ServerLevel level, RandomSource rng, BlockPos pos, BlockState state) {
        BlockPos target = end(level,pos);
        if (canExtend(level, pos, target)) level.setBlockAndUpdate(target,defaultBlockState());
    }
}
