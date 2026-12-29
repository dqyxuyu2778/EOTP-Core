package dev.eotp.forks.betternether;

import dev.latvian.mods.kubejs.block.BlockBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class CutSandstoneBuilder extends BlockBuilder {
    public CutSandstoneBuilder(ResourceLocation id) { super(id); }
    @Override public Block createObject() { return new CutSandstone(createProperties()); }

    private static final class CutSandstone extends Block {
        CutSandstone(Properties properties){super(properties);}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(BlockStateProperties.UP);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext context){
            return defaultBlockState().setValue(BlockStateProperties.UP,!context.getLevel().getBlockState(context.getClickedPos().above()).is(this));
        }
        @Override protected BlockState updateShape(BlockState state,Direction direction,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos adjacent){
            return state.setValue(BlockStateProperties.UP,!level.getBlockState(pos.above()).is(this));
        }
    }
}
