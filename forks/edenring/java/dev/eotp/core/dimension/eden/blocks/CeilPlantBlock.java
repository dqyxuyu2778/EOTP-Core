package dev.eotp.core.dimension.eden.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

public class CeilPlantBlock extends net.minecraft.world.level.block.BushBlock {
	private static final com.mojang.serialization.MapCodec<CeilPlantBlock> CODEC = simpleCodec(CeilPlantBlock::new);
    @Override protected com.mojang.serialization.MapCodec<CeilPlantBlock> codec() { return CODEC; }
    public CeilPlantBlock(Properties settings) {
		super(settings);
	}
	
	@Override
	public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
		BlockState up = world.getBlockState(pos.above());
		return up.isFaceSturdy(world, pos, Direction.DOWN);
	}
}
