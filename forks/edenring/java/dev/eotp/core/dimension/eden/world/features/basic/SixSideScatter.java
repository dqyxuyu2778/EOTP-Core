package dev.eotp.core.dimension.eden.world.features.basic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.eden.blocks.SixSidePlant;

public class SixSideScatter extends net.minecraft.world.level.levelgen.feature.Feature<NoneFeatureConfiguration> {
	private SixSidePlant block;
	
	public SixSideScatter(SixSidePlant block) {
		super(NoneFeatureConfiguration.CODEC);
		this.block = block;
	}
	
	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featurePlaceContext) {
		RandomSource random = featurePlaceContext.random();
		BlockPos center = featurePlaceContext.origin();
		WorldGenLevel level = featurePlaceContext.level();
		
		int minX = center.getX() & 0xFFFFFFF0;
		int minZ = center.getZ() & 0xFFFFFFF0;
		
		int px = minX | random.nextInt(16);
		int py = MHelper.randRange(32, 224, random);
		int pz = minZ | random.nextInt(16);
		
		MutableBlockPos pos = new MutableBlockPos();
		for (int x = -4; x < 5; x++) {
			pos.setX(px + x);
			for (int z = -4; z < 5; z++) {
				pos.setZ(pz + z);
				for (int y = -4; y < 5; y++) {
					pos.setY(py + y);
					if (random.nextInt(3) == 0 && Math.abs(x) + Math.abs(y) + Math.abs(z) < 7) {
						if (level.getBlockState(pos).isAir()) {
							BlockState state = block.getAttachedState(level, pos);
							if (state != null) {
								level.setBlock(pos, state, 2);
							}
						}
					}
				}
			}
		}
		
		return true;
	}
}
