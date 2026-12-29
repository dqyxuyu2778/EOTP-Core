package dev.eotp.core.dimension.eden.world.features.plants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.eden.blocks.EdenBlockProperties;
import dev.eotp.core.dimension.eden.world.features.basic.ScatterFeature;

public class TallMushroomFeature extends ScatterFeature {
	public TallMushroomFeature() {
		super(dev.eotp.core.dimension.eden.EdenFlora.TALL_BALLOON_MUSHROOM.get());
	}
	
	@Override
	protected int getCount(RandomSource random) {
		return MHelper.randRange(5, 10, random);
	}
	
	@Override
	protected void placeBlock(WorldGenLevel level, BlockPos pos, BlockState state) {
		int height = level.getRandom().nextInt(4);
		MutableBlockPos p = pos.mutable();
		for (int i = 0; i <= height; i++) {
			state = state.setValue(EdenBlockProperties.TEXTURE_4, (int) i);
			if (i == height) state = state.setValue(EdenBlockProperties.TEXTURE_4, 3);
			if (level.getBlockState(p.above()).isAir()) {
				level.setBlock(p, state, 2);
				p.setY(p.getY() + 1);
			}
			else {
				state = state.setValue(EdenBlockProperties.TEXTURE_4, 3);
				level.setBlock(p, state, 2);
				return;
			}
		}
	}
}
