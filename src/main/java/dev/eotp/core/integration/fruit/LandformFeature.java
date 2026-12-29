package dev.eotp.core.integration.fruit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.core.registries.BuiltInRegistries;

/** Fit a small number of rock formations to natural juice bays. Runs only during surface generation. */
final class LandformFeature extends Feature<LandformFeature.Config> {
    record Config(boolean cascade) implements FeatureConfiguration {
        static final Codec<Config> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.BOOL.fieldOf("cascade").forGetter(Config::cascade)).apply(b, Config::new));
    }

    LandformFeature() { super(Config.CODEC); }

    @Override public boolean place(FeaturePlaceContext<Config> ctx) {
        var level = ctx.level();
        int sea = ctx.chunkGenerator().getSeaLevel() - 1;
        BlockPos base = ctx.origin().atY(sea);
        if (!FruitWilds.juice(level.getBlockState(base))) return false;
        boolean falls = ctx.config().cascade();
        String region = falls ? "peach" : "citrus";
        var climate = ResourceKey.create(Registries.BIOME, EOTPCore.id("fruit/" + region));
        Direction inland = null;
        int best = -1000;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            var p = base.relative(dir, 13);
            if (!level.getBiome(p).is(climate)) continue;
            int rise = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, p.getX(), p.getZ()) - sea - 1;
            if (rise > best) { best = rise; inland = dir; }
        }
        if (inland == null || best < (falls ? 4 : 0)) return false;
        var frame = new Frame(level, base, inland, region);
        if (falls) {
            if (!(BuiltInRegistries.FLUID.get(FruitWilds.JUICE) instanceof FlowingFluid fluid)) return false;
            return frame.cascade(fluid, Math.min(21, best + 6), ctx.random());
        }
        return frame.arch(ctx.random());
    }

    private static final class Frame {
        final WorldGenLevel level;
        final BlockPos base;
        final Direction inland, side;
        final BlockState face, pale, turf, accent;
        final Map<BlockPos, BlockState> plan = new LinkedHashMap<>();
        Frame(WorldGenLevel level, BlockPos base, Direction inland, String region) {
            this.level = level;
            this.base = base;
            this.inland = inland;
            this.side = inland.getClockWise();
            face = FruitWilds.part(region, "outcrop").defaultBlockState();
            pale = FruitWilds.part(region, region.equals("peach") ? "vein" : "pith").defaultBlockState();
            accent = FruitWilds.part(region, region.equals("peach") ? "marl" : "zest").defaultBlockState();
            turf = BuiltInRegistries.BLOCK.get(EOTPCore.id(region + "_grass_block")).defaultBlockState();
        }
        BlockPos at(int x, int y, int z) { return base.relative(side, x).relative(inland, z).above(y); }
        int ground(int x, int z) {
            BlockPos p = at(x, 0, z);
            return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, p.getX(), p.getZ()) - base.getY() - 1;
        }
        boolean arch(RandomSource random) {
            int r = 12 + random.nextInt(3);
            int height = 15 + random.nextInt(5);
            if (ground(-r, 1) < -16 || ground(r, 1) < -16) return false;
            int open = 0;
            for (int x = -r; x <= r; x++) {
                double span = (double)x / r;
                int axis = (int)Math.round(2 * Math.cos(span * 2.4));
                for (int z = -3; z <= 3; z++) {
                    int near = ground(x, z + axis);
                    int roof = height - (int)(7 * span * span) - (Math.abs(z) == 3 ? 1 : 0)
                            + (random.nextInt(7) == 0 ? 1 : 0);
                    int foot = Math.abs(span) < .71 ? (int)Math.round((height - 5)
                            * Math.sqrt(Math.max(0, 1 - span * span / .51))) + Math.abs(z) / 2 : near + 1;
                    if (near <= 0 && foot > 3 && z == 0) open++;
                    if (near < -21) return false;
                    for (int y = Math.max(foot, near + 1); y <= roof; y++) {
                        var block = switch (roof - y) {
                            case 0 -> turf;
                            case 1, 4 -> accent;
                            case 2, 3 -> pale;
                            default -> face;
                        };
                        plan.put(at(x, y, z + axis), block);
                    }
                }
            }
            if (open < 6 || !clear()) return false;
            write();
            return true;
        }

        boolean cascade(FlowingFluid fluid, int height, RandomSource random) {
            // Two independent spring lips feed one lower pool. Falling columns use the real flowing juice state.
            int split = Math.max(4, height * 2 / 5);
            var source = fluid.defaultFluidState().createLegacyBlock();
            var falling = fluid.getFlowing(8, true).createLegacyBlock();
            int halfWidth = random.nextBoolean() ? 2 : 3;
            int cliff = 5 + random.nextInt(2);
            for (int x = -11; x <= 11; x++) {
                double shoulder = Math.abs((double)x / 12);
                int start = 2 - (int)(4 * shoulder * shoulder);
                int upper = cliff + 3 + (Math.abs(x) >= 4 ? random.nextInt(3) : 0);
                for (int z = start; z <= 15; z++) {
                    int near = ground(x, z);
                    if (near < -17 || (Math.abs(x) <= halfWidth && near > (z < upper ? split : height) + 1))
                        return false;
                    int top = (z < upper ? split : height) + (int)(shoulder * 4)
                            - (int)(Math.max(0, Math.abs(x) - 6) * 1.7)
                            - Math.max(0, z - 11) * 2;
                    if (Math.abs(x) > halfWidth + 1) top += (int)(1.5 * Math.sin(x * .8 + z * .5));
                    if (Math.abs(x) <= halfWidth && z <= upper + 1) top = z < upper ? split : height;
                    for (int y = near + 1; y <= top; y++)
                        plan.put(at(x, y, z), y == top ? turf : y > top - 3 ? pale : (top - y) % 6 == 1 ? accent : face);
                }
                if (Math.abs(x) > halfWidth) continue;
                for (int z = start; z < upper; z++) plan.put(at(x, split, z), source);
                for (int z = upper; z <= upper + 1; z++) plan.put(at(x, height, z), source);
                for (int y = split + 1; y <= height; y++) plan.put(at(x, y, upper - 1), falling);
                for (int y = 1; y <= split; y++) plan.put(at(x, y, start - 1), falling);
            }
            if (!clear()) return false;
            write();
            for (var entry : plan.entrySet()) {
                var f = entry.getValue().getFluidState();
                if (!f.isEmpty()) level.scheduleTick(entry.getKey(), f.getType(), f.getType().getTickDelay(level));
            }
            return true;
        }

        boolean clear() {
            if (plan.isEmpty()) return false;
            for (var p : plan.keySet()) {
                var state = level.getBlockState(p);
                if (!state.isAir() && !FruitWilds.juice(state) && !state.is(GroveFeature.TURF)) return false;
            }
            return true;
        }
        void write() {
            plan.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        }
    }
}
