package dev.eotp.core.dimension;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.dimension.eden.OpenSimplexNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import java.util.ArrayDeque;
import java.util.HashSet;

/** BetterEnd OreLayerFeature. Traverse the connected negative-distance volume in end stone. */
final class EndOreLayer extends Feature<EndOreLayer.Settings> {
    record Settings(BlockState state, float radius, int minY, int maxY) implements FeatureConfiguration {
        static final Codec<Settings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockState.CODEC.fieldOf("state").forGetter(Settings::state),
                Codec.floatRange(0.1f, 28f).fieldOf("radius").forGetter(Settings::radius),
                Codec.INT.fieldOf("min_y").forGetter(Settings::minY),
                Codec.INT.fieldOf("max_y").forGetter(Settings::maxY)).apply(instance, Settings::new));
    }
    EndOreLayer() { super(Settings.CODEC); }
    @Override public boolean place(FeaturePlaceContext<Settings> context) {
        var config = context.config();
        var world = context.level();
        var random = context.random();
        var origin = context.origin();
        float radius = config.radius * 0.5F;
        int r = (int)(radius + 1);
        int low = Math.max(r - 16, 0), high = Math.min(31 - r, 15);
        int x = origin.getX() + random.nextIntBetweenInclusive(low, high);
        int z = origin.getZ() + random.nextIntBetweenInclusive(low, high);
        if (config.maxY < config.minY) return false;
        var center = new BlockPos(x, random.nextIntBetweenInclusive(config.minY, config.maxY), z);
        var noise = new OpenSimplexNoise(world.getSeed());
        var frontier = new ArrayDeque<BlockPos>();
        var seen = new HashSet<BlockPos>();
        var directions = Direction.values();
        frontier.add(BlockPos.ZERO);
        boolean filled = false;
        while (!frontier.isEmpty()) {
            var parent = frontier.removeFirst();
            for (var dir : directions) {
                var rel = parent.relative(dir);
                if (!seen.add(rel)) continue;
                float dx = rel.getX(), dy = rel.getY(), dz = rel.getZ();
                dy += (float)noise.eval((dx + origin.getX()) * 0.1, (dz + origin.getZ()) * 0.1) * 8;
                dy /= 0.2F;
                if (dx * dx + dy * dy + dz * dz >= radius * radius) continue;
                var pos = center.offset(rel);
                if (!world.getBlockState(pos).is(Blocks.END_STONE)) continue;
                world.setBlock(pos, config.state, 2);
                frontier.addLast(rel);
                filled = true;
            }
        }
        return filled;
    }
}
