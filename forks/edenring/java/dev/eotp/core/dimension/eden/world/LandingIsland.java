package dev.eotp.core.dimension.eden.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import dev.eotp.core.dimension.eden.MHelper;


public final class LandingIsland {
	public static void place(WorldGenLevel level, BlockPos center) {
		RandomSource random = level.getRandom();
		int size = MHelper.randRange(5, 9, random);
		
		MutableBlockPos pos = center.mutable();
		if (center.getY() == 0) {
			pos.setY(MHelper.randRange(64, 192, random));
		}
		makeCircle(level, pos, dev.eotp.core.dimension.eden.EdenFlora.EDEN_GRASS.get().defaultBlockState(), size - 1, random);
		
		pos.setY(pos.getY() - 1);
		makeCircle(level, pos, dev.eotp.core.dimension.eden.EdenFlora.EDEN_GRASS.get().defaultBlockState(), size, random);
		
		pos.setY(pos.getY() - 1);
		makeCircle(level, pos, Blocks.DIRT.defaultBlockState(), size - 1, random);
		
		pos.setY(pos.getY() - 1);
		makeCircle(level, pos, Blocks.STONE.defaultBlockState(), size - 2, random);
		
		if (size > 5) {
			pos.setY(pos.getY() - 1);
			makeCircle(level, pos, Blocks.STONE.defaultBlockState(), size - 4, random);
		}
		
		return;
	}
	
	private static void makeCircle(WorldGenLevel level, BlockPos pos, BlockState state, int radius, RandomSource random) {
		MutableBlockPos mut = pos.mutable();
		int r2 = radius * radius;
		for (int x = -radius; x <= radius; x++) {
			int x2 = x * x;
			mut.setX(pos.getX() + x);
			for (int z = -radius; z <= radius; z++) {
				int z2 = z * z;
				mut.setZ(pos.getZ() + z);
				BlockState worldState = level.getBlockState(mut);
				if (x2 + z2 <= r2 - random.nextInt(radius)) {
					if (worldState.isAir() || worldState.canBeReplaced()) {
						BlockState setState = state;
						if (state.is(dev.eotp.core.dimension.eden.EdenFlora.EDEN_GRASS.get()) && !level.getBlockState(mut.above()).isAir()) {
							setState = Blocks.DIRT.defaultBlockState();
						}
						level.setBlock(mut, setState, 2);
					}
				}
			}
		}
	}
}
