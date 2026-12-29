package dev.eotp.core.dimension.eden.interfaces;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import dev.eotp.core.dimension.eden.client.environment.animation.SpriteAnimation;

@FunctionalInterface
public interface SpriteInitializer {
	SpriteAnimation init(BlockPos origin, RandomSource random);
}
