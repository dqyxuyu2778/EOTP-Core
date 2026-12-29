package dev.eotp.core.dimension.end;

import dev.eotp.core.dimension.ForkContent;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class BulbVineSeed extends Block implements BonemealableBlock {
    public BulbVineSeed(){super(Properties.ofFullCopy(Blocks.WEEPING_VINES).randomTicks());}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(BlockStateProperties.AGE_3);}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        var above=pos.above();return level.getBlockState(above).isFaceSturdy(level,above,Direction.DOWN);
    }
    @Override protected BlockState updateShape(BlockState state,Direction face,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos other){
        return canSurvive(state,level,pos)?state:Blocks.AIR.defaultBlockState();
    }
    @Override public boolean isValidBonemealTarget(LevelReader level,BlockPos pos,BlockState state){return true;}
    @Override public boolean isBonemealSuccess(Level level,RandomSource random,BlockPos pos,BlockState state){return true;}
    @Override public void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        if(random.nextInt(8)==0)performBonemeal(level,random,pos,state);
    }
    @Override public void performBonemeal(ServerLevel level,RandomSource random,BlockPos pos,BlockState state){
        int age=state.getValue(BlockStateProperties.AGE_3);
        if(age<3){level.setBlockAndUpdate(pos,state.setValue(BlockStateProperties.AGE_3,age+1));return;}
        int height=BlocksHelper.downRay(level,pos,random.nextInt(24))-1;
        if(height<=2)return;
        var vine=BuiltInRegistries.BLOCK.getOptional(ForkContent.id("betterend/bulb_vine")).orElseThrow().defaultBlockState();
        for(int i=0;i<=height;i++)level.setBlock(pos.below(i),vine.setValue(BlocksHelper.SHAPE,i==0?"top":i==height?"bottom":"middle"),2);
    }
}
