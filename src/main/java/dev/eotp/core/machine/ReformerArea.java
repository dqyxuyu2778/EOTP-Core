package dev.eotp.core.machine;

import java.util.ArrayList;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Only the sampling footprint survives a work cycle. Never retain chunks or biome holders. */
final class ReformerArea {
    record Column(int chunk, int x, int z) {
        int bit() { return 1 << (x + 4 * z); }
    }

    private final int centerX, centerZ, radius;
    private final int minX, minZ, width;
    private final int[] masks;
    private final Column[] columns;

    ReformerArea(BlockPos center, int radius) {
        this.radius = radius;
        centerX = center.getX();
        centerZ = center.getZ();
        minX = (centerX - radius) >> 4;
        minZ = (centerZ - radius) >> 4;
        width = ((centerX + radius) >> 4) - minX + 1;
        masks = new int[width * (((centerZ + radius) >> 4) - minZ + 1)];
        var ordered = new ArrayList<Column>();
        // Keep the original X-major order, including at negative chunk borders.
        for (int x = QuartPos.fromBlock(centerX - radius); x <= QuartPos.fromBlock(centerX + radius); x++) {
            int dx = distance(centerX, x);
            for (int z = QuartPos.fromBlock(centerZ - radius); z <= QuartPos.fromBlock(centerZ + radius); z++) {
                int dz = distance(centerZ, z);
                if (dx * dx + dz * dz > radius * radius) continue;
                int chunk = (QuartPos.toSection(x) - minX) + width * (QuartPos.toSection(z) - minZ);
                Column column = new Column(chunk, x & 3, z & 3);
                masks[chunk] |= column.bit();
                ordered.add(column);
            }
        }
        columns = ordered.toArray(Column[]::new);
    }

    private static int distance(int pos, int quart) {
        int min = QuartPos.toBlock(quart);
        return pos - Math.clamp(pos, min, min + 3);
    }

    boolean matches(BlockPos pos, int r) { return centerX == pos.getX() && centerZ == pos.getZ() && radius == r; }
    int size() { return masks.length; }
    int chunkX(int i) { return minX + i % width; }
    int chunkZ(int i) { return minZ + i / width; }
    int mask(int i) { return masks[i]; }

    Column select(int[] different, int index) {
        for (var c : columns)
            if ((different[c.chunk] & c.bit()) != 0 && index-- == 0) return c;
        throw new IndexOutOfBoundsException("Missing biome column");
    }

    // One bit for each of the 4 x 4 biome columns of a chunk. A palette can reject an
    // entire section, but a positive result still needs checking (unused palette entries).
    static int different(LevelChunkSection[] sections, int wanted, ResourceKey<Biome> target) {
        int found = 0;
        Predicate<Holder<Biome>> mismatch = value -> !value.is(target);
        for (var section : sections) {
            if (!section.getBiomes().maybeHas(mismatch)) continue;
            for (int todo = wanted & ~found; todo != 0; todo &= todo - 1) {
                int slot = Integer.numberOfTrailingZeros(todo);
                if (differs(section, slot & 3, slot >> 2, target)) found |= 1 << slot;
            }
            if (found == wanted) break;
        }
        return found;
    }

    private static boolean differs(LevelChunkSection section, int x, int z, ResourceKey<Biome> target) {
        for (int y = 0; y < 4; y++)
            if (!section.getNoiseBiome(x, y, z).is(target)) return true;
        return false;
    }

    static void replace(LevelChunkSection section, Column selected, ResourceKey<Biome> target,
                        Holder<Biome> replacement, Climate.Sampler sampler, int originX, int originY, int originZ) {
        if (!differs(section, selected.x, selected.z, target)) return;
        // Let Minecraft rebuild the palette. Do not cast/mutate its read-only container.
        section.fillBiomesFromNoise((x, y, z, unused) ->
                (x & 3) == selected.x && (z & 3) == selected.z
                        ? replacement : section.getNoiseBiome(x & 3, y & 3, z & 3),
                sampler, originX, originY, originZ);
    }
}
