package dev.eotp.core.dimension.end;


import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.data.models.blockstates.PropertyDispatch;
import net.minecraft.data.models.blockstates.Variant;
import net.minecraft.data.models.blockstates.VariantProperties;
import net.minecraft.data.models.model.TextureMapping;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.minecraft.world.level.block.state.BlockBehaviour;

import com.google.common.collect.Maps;

import java.util.EnumMap;

public class ChandelierBlock extends Block {
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING=net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext use){
        for(var dir:use.getNearestLookingDirections()){
            var state=defaultBlockState().setValue(FACING,dir.getOpposite());
            if(state.canSurvive(use.getLevel(),use.getClickedPos()))return state;
        }
        return null;
    }
    @Override public boolean canSurvive(BlockState state,net.minecraft.world.level.LevelReader level,BlockPos pos){
        var facing=state.getValue(FACING);var support=pos.relative(facing.getOpposite());
        return Block.canSupportCenter(level,support,facing);
    }
    @Override public BlockState updateShape(BlockState state,Direction dir,BlockState neighbor,net.minecraft.world.level.LevelAccessor level,BlockPos pos,BlockPos other){
        return dir==state.getValue(FACING).getOpposite()&&!canSurvive(state,level,pos)?net.minecraft.world.level.block.Blocks.AIR.defaultBlockState():state;
    }
    @Override public BlockState rotate(BlockState s,net.minecraft.world.level.block.Rotation rot){return s.setValue(FACING,rot.rotate(s.getValue(FACING)));}
    @Override public BlockState mirror(BlockState s,net.minecraft.world.level.block.Mirror m){return rotate(s,m.getRotation(s.getValue(FACING)));}
    private static final EnumMap<Direction, VoxelShape> BOUNDING_SHAPES = Maps.newEnumMap(Direction.class);

    public ChandelierBlock(Block source) {
        super(BlockBehaviour.Properties.ofFullCopy(source)
                                 .lightLevel((bs) -> 15)
                                 .noCollission()
                                 .noOcclusion()
                                 .requiresCorrectToolForDrops());
    }


    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return BOUNDING_SHAPES.get(state.getValue(FACING));
    }

    static {
        BOUNDING_SHAPES.put(Direction.UP, Block.box(5, 0, 5, 11, 13, 11));
        BOUNDING_SHAPES.put(Direction.DOWN, Block.box(5, 3, 5, 11, 16, 11));
        BOUNDING_SHAPES.put(Direction.NORTH, Shapes.box(0.0, 0.0, 0.5, 1.0, 1.0, 1.0));
        BOUNDING_SHAPES.put(Direction.SOUTH, Shapes.box(0.0, 0.0, 0.0, 1.0, 1.0, 0.5));
        BOUNDING_SHAPES.put(Direction.WEST, Shapes.box(0.5, 0.0, 0.0, 1.0, 1.0, 1.0));
        BOUNDING_SHAPES.put(Direction.EAST, Shapes.box(0.0, 0.0, 0.0, 0.5, 1.0, 1.0));
    }
}
