package dev.eotp.core.dimension.eden.world.features.plants;

import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.eden.world.features.basic.CeilScatterFeature;

public class VineFeature extends CeilScatterFeature {
	@Override
	protected void generate(WorldGenLevel level, MutableBlockPos pos, RandomSource random) {
		BlockState bottom = dev.eotp.core.dimension.eden.EdenFlora.EDEN_VINE.get().defaultBlockState().setValue(dev.eotp.core.dimension.eden.blocks.EdenVineBlock.SEGMENT, dev.eotp.core.dimension.eden.blocks.EdenVineBlock.Segment.BOTTOM);
		BlockState middle = dev.eotp.core.dimension.eden.EdenFlora.EDEN_VINE.get().defaultBlockState().setValue(dev.eotp.core.dimension.eden.blocks.EdenVineBlock.SEGMENT, dev.eotp.core.dimension.eden.blocks.EdenVineBlock.Segment.MIDDLE);
		BlockState top = dev.eotp.core.dimension.eden.EdenFlora.EDEN_VINE.get().defaultBlockState().setValue(dev.eotp.core.dimension.eden.blocks.EdenVineBlock.SEGMENT, dev.eotp.core.dimension.eden.blocks.EdenVineBlock.Segment.TOP);
		int length = MHelper.randRange(5, 10, random);
		int max = length - 1;
		for (int i = 0; i < length; i++) {
			if (level.getBlockState(pos).isAir()) {
				level.setBlock(pos, i == 0 ? top : i == max ? bottom : middle, 2);
			}
			else {
				pos.setY(pos.getY() + 1);
				level.setBlock(pos, bottom, 2);
				return;
			}
			pos.setY(pos.getY() - 1);
		}
	}
}
