package dev.eotp.core.dimension.eden.world.features.basic;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import dev.eotp.core.dimension.eden.MHelper;

public class DoubleScatterFeature extends ScatterFeature {
	private int count;
	
	public DoubleScatterFeature(Block block, int count) {
		super(block);
		this.count = count;
	}
	
	public DoubleScatterFeature(Block block) {
		this(block, 20);
	}
	
	@Override
	protected int getCount(RandomSource random) {
		return MHelper.randRange(count >> 1, count, random);
	}
	
	@Override
	protected void placeBlock(WorldGenLevel level, BlockPos pos, BlockState state) {
		BlockPos above = pos.above();
		if (level.getBlockState(above).isAir()) {
			level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			level.setBlock(above, state.setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}
}
