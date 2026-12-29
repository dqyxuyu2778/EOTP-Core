package dev.eotp.core.dimension.nether;

import dev.eotp.core.dimension.ecology.BlocksHelper;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class WhisperingGourdVine extends Block implements BonemealableBlock {
    public WhisperingGourdVine(){
        super(Properties.ofFullCopy(Blocks.WEEPING_VINES).randomTicks());
        registerDefaultState(defaultBlockState().setValue(BlocksHelper.SHAPE,"bottom"));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(BlocksHelper.SHAPE);}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx){return box(2,0,2,14,16,14);}
    @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        var above=level.getBlockState(pos.above());
        return above.is(this)||above.is(BlockTags.LEAVES)||canSupportCenter(level,pos.above(),Direction.DOWN);
    }
    @Override protected BlockState updateShape(BlockState state,Direction side,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos adjacent){
        if(!canSurvive(state,level,pos))return Blocks.AIR.defaultBlockState();
        String part="bottom";
        if(level.getBlockState(pos.below()).is(this))part=level.getBlockState(pos.above()).is(this)?"middle":"top";
        return state.setValue(BlocksHelper.SHAPE,part);
    }
    @Override public boolean isValidBonemealTarget(LevelReader level,BlockPos pos,BlockState state){
        BlockPos bottom=pos,top=pos;
        while(level.getBlockState(bottom).is(this))bottom=bottom.below();
        while(level.getBlockState(top).is(this))top=top.above();
        return level.isEmptyBlock(bottom)&&level.isEmptyBlock(bottom.below())&&top.getY()-bottom.getY()<=6;
    }
    @Override public boolean isBonemealSuccess(Level level,RandomSource random,BlockPos pos,BlockState state){return isValidBonemealTarget(level,pos,state);}
    @Override public void performBonemeal(ServerLevel level,RandomSource random,BlockPos pos,BlockState state){
        BlocksHelper.setWithoutUpdate(level,pos,state.setValue(BlocksHelper.SHAPE,level.getBlockState(pos.above()).is(this)?"middle":"top"));
        BlockPos bottom=pos;
        while(level.getBlockState(bottom).is(this))bottom=bottom.below();
        level.setBlockAndUpdate(bottom,defaultBlockState());
    }
    @Override protected boolean isRandomlyTicking(BlockState state){return state.getValue(BlocksHelper.SHAPE).equals("bottom");}
    @Override protected void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        if(random.nextInt(16)==0&&isValidBonemealTarget(level,pos,state))performBonemeal(level,random,pos,state);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack tool,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(!tool.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHEARS_HARVEST)||!state.getValue(BlocksHelper.SHAPE).equals("middle"))
            return super.useItemOn(tool,state,level,pos,player,hand,hit);
        if(!level.isClientSide){
            level.setBlockAndUpdate(pos,state.setValue(BlocksHelper.SHAPE,"bottom"));
            var fruit=BuiltInRegistries.ITEM.get(ResourceLocation.parse("betternether:betternether/basic/whispering_gourd"));
            int count=level.random.nextBoolean()?2:1;
            for(int i=0;i<count;i++)level.addFreshEntity(new ItemEntity(level,pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,new ItemStack(fruit)));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
