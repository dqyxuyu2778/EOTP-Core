package dev.eotp.core.dimension.eden.interfaces;

import net.minecraft.util.RandomSource;

@FunctionalInterface
public interface BiomeCountProvider {
	int getCount(net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> biome, RandomSource random);
}
