package dev.eotp.core.dimension.furniture;

import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

class PortSeatBlock extends Block {
    static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    final boolean tall;
    final double seatHeight;
    final VoxelShape outline;
    PortSeatBlock(Properties props, boolean tall, boolean bar) {
        super(props.noOcclusion());
        this.tall=tall;
        this.seatHeight=((tall?10:bar?15:9)-3)/16.0;
        this.outline=bar?box(4,0,4,12,16,12):box(2,0,2,14,10,14);
        registerDefaultState(defaultBlockState().setValue(FACING,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        return defaultBlockState().setValue(FACING,ctx.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState state,Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(FACING)));}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx){return outline;}

    private EntityChair findOrCreate(Level level,BlockPos pos,BlockState state) {
        var existing=level.getEntitiesOfClass(EntityChair.class,new AABB(pos));
        if(!existing.isEmpty())return existing.getFirst();
        var seat=Seats.ENTITY.get().create(level);
        if(seat==null)return null;
        seat.moveTo(pos.getX()+0.5,pos.getY()+seatHeight,pos.getZ()+0.5,state.getValue(FACING).getOpposite().toYRot(),0);
        seat.setInvisible(true);
        seat.setNoGravity(true);
        seat.setSilent(true);
        return level.addFreshEntity(seat)?seat:null;
    }
    @Override protected void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moved){
        super.onPlace(state,level,pos,old,moved);
        if(!level.isClientSide && !old.is(this) && !(tall && state.getValue(Backed.TOP)))findOrCreate(level,pos,state);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(player.isSpectator() || player.isPassenger())return ItemInteractionResult.FAIL;
        if(level.isClientSide)return ItemInteractionResult.SUCCESS;
        var seat=findOrCreate(level,tall && state.getValue(Backed.TOP)?pos.below():pos,state);
        if(seat==null || seat.isVehicle() || !player.startRiding(seat,true))return ItemInteractionResult.FAIL;
        float yaw=state.getValue(FACING).getOpposite().toYRot();
        player.setYBodyRot(yaw);
        player.setYHeadRot(yaw);
        return ItemInteractionResult.SUCCESS;
    }

    static final class Backed extends PortSeatBlock {
        static final BooleanProperty TOP=BooleanProperty.create("top");
        private static final VoxelShape BOTTOM_SHAPE=box(3,0,3,13,16,13), TOP_SHAPE=box(3,0,3,13,6,13), COLLIDER=box(3,0,3,13,10,13);
        Backed(Properties props){super(props,true,false);registerDefaultState(defaultBlockState().setValue(TOP,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(TOP);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){return s.getValue(TOP)?TOP_SHAPE:BOTTOM_SHAPE;}
        @Override protected VoxelShape getCollisionShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){return s.getValue(TOP)?Shapes.empty():COLLIDER;}
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
            var pos=ctx.getClickedPos().above();
            return ctx.getLevel().isOutsideBuildHeight(pos)||!ctx.getLevel().getBlockState(pos).canBeReplaced(ctx)?null:super.getStateForPlacement(ctx);
        }
        @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
            if(!level.isClientSide)level.setBlock(pos.above(),state.setValue(TOP,true),Block.UPDATE_ALL);
        }
        @Override protected BlockState updateShape(BlockState state,Direction dir,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos other){
            boolean top=state.getValue(TOP);
            if(dir==(top?Direction.DOWN:Direction.UP) && (!neighbor.is(this)||neighbor.getValue(TOP)==top))return Blocks.AIR.defaultBlockState();
            return super.updateShape(state,dir,neighbor,level,pos,other);
        }
        @Override public BlockState playerWillDestroy(Level world,BlockPos pos,BlockState state,Player player){
            if(state.getValue(TOP) && !world.isClientSide && world.getBlockState(pos.below()).is(this)){
                world.destroyBlock(pos.below(),!player.isCreative(),player);
            }
            return super.playerWillDestroy(world,pos,state,player);
        }
    }
}
