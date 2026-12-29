package dev.eotp.core.dimension.eden.world.features.plants;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.eden.blocks.LimphiumSapling;

import dev.eotp.core.dimension.eden.world.features.basic.ScatterFeature;

public class LimphiumFeature extends ScatterFeature {
	public LimphiumFeature() {
		super(dev.eotp.core.dimension.eden.EdenFlora.LIMPHIUM_SAPLING.get());
	}
	
	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> fpc) {
		BlockPos origin = fpc.origin();
		WorldGenLevel level = fpc.level();
		origin = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, origin);
		return super.place(new FeaturePlaceContext<>(fpc.topFeature(), level, fpc.chunkGenerator(), fpc.random(), origin, fpc.config()));
	}
	
	@Override
	protected int getCount(RandomSource random) {
		return MHelper.randRange(5, 10, random);
	}
	
	@Override
	protected void placeBlock(WorldGenLevel level, BlockPos pos, BlockState state) {
		LimphiumSapling.grow(level, level.getRandom(), pos, state);
	}
}
