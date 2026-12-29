package dev.eotp.core.dimension.ecology;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
public final class BlocksHelper {
    public static final Direction[] HORIZONTAL = {Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST};
    public static final Property<String> SHAPE = new EcologicalBlock.StateNames("shape", List.of("bottom","middle","top"));
    public static final IntegerProperty COLOR = IntegerProperty.create("color",0,7);
    public static final BooleanProperty TRANSITION = BooleanProperty.create("transition");
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    public static final TagKey<Block> END_STONES = TagKey.create(Registries.BLOCK,ResourceLocation.parse("betterend:betterend/end_stones"));
    public static void setWithoutUpdate(LevelAccessor world, BlockPos pos, BlockState state) {
        if (!world.isOutsideBuildHeight(pos) && (!(world instanceof WorldGenLevel g) || g.ensureCanWrite(pos)))
            world.setBlock(pos,state,Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
    public static void setWithoutUpdate(LevelAccessor world, BlockPos pos, Block block) {
        setWithoutUpdate(world,pos,block.defaultBlockState());
    }
    public static int upRay(LevelAccessor world, BlockPos pos, int max) { int i=1; while(i<max && world.isEmptyBlock(pos.above(i))) i++; return i-1; }
    public static int downRay(LevelAccessor world, BlockPos pos, int max) { int i=1; while(i<max && world.isEmptyBlock(pos.below(i))) i++; return i-1; }
    public static org.joml.Vector3f randomHorizontal(net.minecraft.util.RandomSource random) { double a=random.nextDouble()*Math.PI*2;return new org.joml.Vector3f((float)Math.cos(a),0,(float)Math.sin(a)); }
    public static boolean replaceableOrPlant(BlockState state) {return state.canBeReplaced() || !state.blocksMotion();}
}
