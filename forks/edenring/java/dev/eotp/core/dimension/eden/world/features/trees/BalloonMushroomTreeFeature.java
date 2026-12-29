package dev.eotp.core.dimension.eden.world.features.trees;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.eden.blocks.EdenBlockProperties;
import dev.eotp.core.dimension.eden.blocks.EdenBlockProperties.BalloonMushroomStemState;
import dev.eotp.core.dimension.eden.blocks.EdenBlockProperties.QuadShape;
import java.util.ArrayList;
import java.util.List;

public class BalloonMushroomTreeFeature extends net.minecraft.world.level.levelgen.feature.Feature<NoneFeatureConfiguration> {
    public BalloonMushroomTreeFeature() {super(NoneFeatureConfiguration.CODEC);}
	@Override
	@SuppressWarnings("deprecation")
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featurePlaceContext) {
		WorldGenLevel level = featurePlaceContext.level();
		BlockPos center = featurePlaceContext.origin();
		RandomSource random = featurePlaceContext.random();
		
		Block below = level.getBlockState(center.below()).getBlock();
		if (!(below instanceof GrassBlock) && below != Blocks.DIRT) {
			return false;
		}
		
		MutableBlockPos pos = center.mutable();
		int h = MHelper.randRange(5, 9, random);
		for (int i = 1; i <= h; i++) {
			pos.setY(center.getY() + i);
			if (!level.getBlockState(pos).isAir()) {
				h = i - 1;
			}
		}
		if (h < 5) {
			h = random.nextInt(4);
			pos.setY(center.getY());
			BlockState tall = dev.eotp.core.dimension.eden.EdenFlora.TALL_BALLOON_MUSHROOM.get().defaultBlockState();
			for (int i = 0; i <= h; i++) {
				BlockState state = tall.setValue(EdenBlockProperties.TEXTURE_4, (int) i);
				if (i == h) state = state.setValue(EdenBlockProperties.TEXTURE_4, 3);
				if (level.getBlockState(pos.above()).isAir()) {
					level.setBlock(pos, state, 2);
					pos.setY(pos.getY() + 1);
				}
				else {
					state = state.setValue(EdenBlockProperties.TEXTURE_4, 3);
					level.setBlock(pos, state, 2);
					return true;
				}
			}
			return true;
		}
		
		BlockState block = dev.eotp.core.dimension.eden.EdenFlora.BALLOON_MUSHROOM_BLOCK.get().defaultBlockState();
		BlockState stem = dev.eotp.core.dimension.eden.EdenFlora.BALLOON_MUSHROOM_STEM.get().defaultBlockState();
		if (h > 5 && random.nextInt(6) == 0) {
			for (int i = 0; i < h; i++) {
				pos.setY(center.getY() + i);
				level.setBlock(pos, stem, 2);
			}
			
			List<BlockPos> updateBlocks = new ArrayList<BlockPos>(27);
			BlockState head = block.setValue(EdenBlockProperties.NATURAL, true);
			
			BlockState hymenophore = dev.eotp.core.dimension.eden.EdenFlora.BALLOON_MUSHROOM_HYMENOPHORE.get().defaultBlockState();
			BlockState hymenophoreBottom = hymenophore.setValue(EdenBlockProperties.QUAD_SHAPE, QuadShape.BOTTOM);
			BlockState hymenophoreSmall = hymenophore.setValue(EdenBlockProperties.QUAD_SHAPE, QuadShape.SMALL);
			BlockState hymenophoreTop = hymenophore.setValue(EdenBlockProperties.QUAD_SHAPE, QuadShape.TOP);
			
			for (int x = -1; x < 2; x++) {
				pos.setX(center.getX() + x);
				for (int z = -1; z < 2; z++) {
					pos.setZ(center.getZ() + z);
					pos.setY(center.getY() + h - 1);
					if (level.getBlockState(pos).isAir()) {
						if (x == 0 || z == 0) {
							BlockPos bpos = pos.below();
							if (level.getBlockState(bpos).isAir()) {
								level.setBlock(pos, hymenophoreTop, 2);
								level.setBlock(bpos, hymenophoreBottom, 2);
							}
							else {
								level.setBlock(pos, hymenophoreSmall, 2);
							}
						}
						else {
							level.setBlock(pos, hymenophoreSmall, 2);
						}
					}
					for (int y = 0; y < 3; y++) {
						pos.setY(center.getY() + h + y);
						if (level.getBlockState(pos).isAir()) {
							level.setBlock(pos, y == 0 ? head : block, 2);
							updateBlocks.add(pos.immutable());
						}
					}
				}
			}
			updateBlocks.forEach(p -> {
				BlockState s = level.getBlockState(p);
				s = s.updateShape(Direction.UP, Blocks.AIR.defaultBlockState(), level, p, p);
				level.setBlock(p, s, 2);
			});
		}
		else {
			BlockState thin = stem.setValue(EdenBlockProperties.BALLOON_MUSHROOM_STEM, BalloonMushroomStemState.THIN);
			BlockState thin_up = stem.setValue(EdenBlockProperties.BALLOON_MUSHROOM_STEM, BalloonMushroomStemState.THIN_TOP);
			int hMax = h - 1;
			for (int i = 0; i < h; i++) {
				pos.setY(center.getY() + i);
				level.setBlock(pos, i == hMax ? thin_up : thin, 2);
			}
			pos.setY(center.getY() + h);
			level.setBlock(pos, block.setValue(EdenBlockProperties.NATURAL, true), 2);
		}
		
		return true;
	}
}
