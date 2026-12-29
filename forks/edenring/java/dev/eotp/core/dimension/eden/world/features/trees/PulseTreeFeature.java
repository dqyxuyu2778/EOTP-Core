package dev.eotp.core.dimension.eden.world.features.trees;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.eden.blocks.EdenBlockProperties;
import dev.eotp.core.dimension.eden.blocks.EdenBlockProperties.PulseTreeState;

public class PulseTreeFeature extends net.minecraft.world.level.levelgen.feature.Feature<NoneFeatureConfiguration> {
    public PulseTreeFeature() {super(NoneFeatureConfiguration.CODEC);}
	@Override
	@SuppressWarnings("deprecation")
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featurePlaceContext) {
		WorldGenLevel level = featurePlaceContext.level();
		BlockPos center = featurePlaceContext.origin();
		RandomSource random = featurePlaceContext.random();
		
		if (!dev.eotp.core.dimension.eden.EdenFlora.PULSE_TREE_SAPLING.get().defaultBlockState().canSurvive(level, center)) {
			return false;
		}
		
		MutableBlockPos pos = center.mutable();
		int h = MHelper.randRange(5, 12, random);
		for (int i = 1; i < h; i++) {
			pos.setY(center.getY() + i);
			if (!level.getBlockState(pos).isAir()) {
				h = i - 1;
				break;
			}
		}
		
		if (h < 5) {
			return false;
		}
		
		BlockState headMedium = dev.eotp.core.dimension.eden.EdenFlora.PULSE_TREE.get().defaultBlockState().setValue(EdenBlockProperties.PULSE_TREE, PulseTreeState.HEAD_MEDIUM);
		BlockState headSmall = dev.eotp.core.dimension.eden.EdenFlora.PULSE_TREE.get().defaultBlockState().setValue(EdenBlockProperties.PULSE_TREE, PulseTreeState.HEAD_SMALL);
		BlockState headBig = dev.eotp.core.dimension.eden.EdenFlora.PULSE_TREE.get().defaultBlockState().setValue(EdenBlockProperties.PULSE_TREE, PulseTreeState.HEAD_BIG);
		BlockState stem = dev.eotp.core.dimension.eden.EdenFlora.PULSE_TREE.get().defaultBlockState();
		int mediumCount = Mth.floor(h * 0.2F + 0.5F);
		int offsetCount = MHelper.randRange(2, 3, random);
		int bigCount = h - offsetCount - mediumCount * 2 - 1;
		
		pos.setY(center.getY());
		for (int i = 0; i < offsetCount; i++) {
			level.setBlock(pos, stem, 2);
			pos.setY(pos.getY() + 1);
		}
		
		for (int i = 0; i < mediumCount; i++) {
			level.setBlock(pos, headMedium, 2);
			pos.setY(pos.getY() + 1);
		}
		
		for (int i = 0; i < bigCount; i++) {
			level.setBlock(pos, headBig, 2);
			pos.setY(pos.getY() + 1);
		}
		
		for (int i = 0; i < mediumCount; i++) {
			level.setBlock(pos, headMedium, 2);
			pos.setY(pos.getY() + 1);
		}
		
		level.setBlock(pos, headSmall, 2);
		
		return true;
	}
}
