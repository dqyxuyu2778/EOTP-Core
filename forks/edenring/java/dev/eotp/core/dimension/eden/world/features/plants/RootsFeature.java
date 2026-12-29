package dev.eotp.core.dimension.eden.world.features.plants;

import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import dev.eotp.core.dimension.eden.world.features.basic.CeilScatterFeature;

public class RootsFeature extends CeilScatterFeature {
	@Override
	protected void generate(WorldGenLevel level, MutableBlockPos pos, RandomSource random) {
		level.setBlock(pos, Blocks.HANGING_ROOTS.defaultBlockState(), 2);
	}
}
