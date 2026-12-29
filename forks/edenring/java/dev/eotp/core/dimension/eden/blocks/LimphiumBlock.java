package dev.eotp.core.dimension.eden.blocks;

import com.google.common.collect.Lists;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.storage.loot.LootParams;

import dev.eotp.core.dimension.eden.MHelper;
import java.util.List;

public class LimphiumBlock extends net.minecraft.world.level.block.BushBlock {
    protected com.mojang.serialization.MapCodec<LimphiumBlock> codec(){return simpleCodec(unused -> new LimphiumBlock());}
	public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
	
	public LimphiumBlock() {
		super(Properties.ofFullCopy(Blocks.TALL_GRASS));
	}
	
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
		stateManager.add(HALF);
	}
	
	@Override
	public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
		Half half = state.getValue(HALF);
		if (half == Half.TOP) return world.getBlockState(pos.below()).is(this);
		BlockState below = world.getBlockState(pos.below());
		BlockState above = world.getBlockState(pos.above());
		return above.is(this) && (below.is(this) || mayPlaceOn(below, world, pos.below()));
	}
	
	@Override
	public BlockState updateShape(BlockState state, Direction facing, BlockState neighborState, LevelAccessor world, BlockPos pos, BlockPos neighborPos) {
		return canSurvive(state, world, pos) ? state : Blocks.AIR.defaultBlockState();
	}
	
}
