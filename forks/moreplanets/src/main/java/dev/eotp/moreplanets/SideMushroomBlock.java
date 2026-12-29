package dev.eotp.moreplanets;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;
/** Original Oscalea-log attachment and directional outline. */
public final class SideMushroomBlock extends HorizontalDirectionalBlock {
 public static final MapCodec<SideMushroomBlock> CODEC=simpleCodec(SideMushroomBlock::new);
 public SideMushroomBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
 @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec(){return CODEC;}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
 @Override public BlockState getStateForPlacement(BlockPlaceContext c){var d=c.getClickedFace();return defaultBlockState().setValue(FACING,d.getAxis().isHorizontal()?d.getOpposite():Direction.NORTH);}
 @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p){for(var d:Direction.Plane.HORIZONTAL)if(w.getBlockState(p.relative(d)).is(MorePlanets.CONTENT.get("oscalea_log").get()))return true;return false;}
 @Override protected BlockState updateShape(BlockState s,Direction d,BlockState adjacent,LevelAccessor w,BlockPos p,BlockPos q){return canSurvive(s,w,p)?s:Blocks.AIR.defaultBlockState();}
 @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){return switch(s.getValue(FACING)){
 case SOUTH -> Block.box(5,5,10.6,11,12,16);case WEST -> Block.box(0,5,5,5.16,12,11);case EAST -> Block.box(10.76,5,5,16,12,11);default -> Block.box(5,5,0,11,12,5.4);};}
}
