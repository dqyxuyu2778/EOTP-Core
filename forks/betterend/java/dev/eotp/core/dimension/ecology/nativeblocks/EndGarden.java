package dev.eotp.core.dimension.ecology.nativeblocks;

import dev.eotp.core.dimension.ecology.plants.HydraluxSaplingBlockGrowth;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.shapes.*;

public abstract class EndGarden extends Block implements BonemealableBlock {
    protected EndGarden(Properties properties) {
        super(properties.randomTicks());
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.AGE_3, 0));
    }
    static Block block(String id) { return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(BlockStateProperties.AGE_3); }
    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) { return true; }
    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) { return isValidBonemealTarget(level,pos,state); }
    protected void advance(ServerLevel level, BlockPos pos, BlockState state) {
        int age=state.getValue(BlockStateProperties.AGE_3);
        if(age<3)level.setBlockAndUpdate(pos,state.setValue(BlockStateProperties.AGE_3,age+1));
    }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos adjacent) {
        return canSurvive(state,level,pos) ? state : Blocks.AIR.defaultBlockState();
    }
    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if(isValidBonemealTarget(level,pos,state) && random.nextInt(8)==0)performBonemeal(level,random,pos,state);
    }

    public static class Berry extends EndGarden {
        private final String terrain;
        public Berry(){this("shadow_grass");}
        public Berry(String terrain){super(Properties.ofFullCopy(Blocks.WHEAT).noCollission()); this.terrain=terrain;}
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx){return terrain.equals("shadow_grass") ? box(1,0,1,15,8,15) : box(2,0,2,14,14,14);}
        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos){return level.getBlockState(pos.below()).is(block("betterend:betterend/basic/"+terrain));}
        @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state){return state.getValue(BlockStateProperties.AGE_3)<3;}
        @Override public void performBonemeal(ServerLevel level,RandomSource random, BlockPos pos,BlockState state){advance(level,pos,state);}
    }

    @FunctionalInterface
    public interface AdultGrowth { void grow(WorldGenLevel level, RandomSource random, BlockPos pos); }

    public static final class LandSeed extends EndGarden {
        private final java.util.function.Predicate<BlockState> soil;
        private final AdultGrowth growth;
        public LandSeed(Properties props, java.util.function.Predicate<BlockState> soil, AdultGrowth growth) {
            super(props); this.soil=soil; this.growth=growth;
        }
        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return soil.test(level.getBlockState(pos.below()));
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return box(2,0,2,14,14,14);
        }
        @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            if(state.getValue(BlockStateProperties.AGE_3)<3) advance(level,pos,state);
            else growth.grow(level,random,pos);
        }
    }

    public static final class WaterSeed extends EndGarden {
        private final java.util.function.Predicate<BlockState> soil;
        private final AdultGrowth growth;
        public WaterSeed(){this(s -> s.is(block("betterend:betterend/basic/sulphuric_rock")), new HydraluxSaplingBlockGrowth()::grow);}
        public WaterSeed(java.util.function.Predicate<BlockState> soil, AdultGrowth growth){
            super(Properties.ofFullCopy(Blocks.SEAGRASS));
            this.soil=soil;
            this.growth=growth;
        }
        @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
            return soil.test(level.getBlockState(pos.below())) && level.getFluidState(pos).getType()==Fluids.WATER;
        }
        @Override protected FluidState getFluidState(BlockState state){return Fluids.WATER.getSource(false);}
        @Override protected BlockState updateShape(BlockState state,Direction side,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos adjacent){
            if(!canSurvive(state,level,pos))level.scheduleTick(pos,this,1);
            return state;
        }
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random){
            if(!canSurvive(state,level,pos))level.destroyBlock(pos,true);
            else performBonemeal(level,random,pos,state);
        }
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random){tick(state,level,pos,random);}
        @Override public void performBonemeal(ServerLevel level,RandomSource random,BlockPos pos,BlockState state){
            if(random.nextInt(4)!=0)return;
            if(state.getValue(BlockStateProperties.AGE_3)<3)advance(level,pos,state);
            else growth.grow(level,random,pos);
        }
    }
}
