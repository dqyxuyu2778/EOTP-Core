package dev.eotp.core.machine;

import com.mojang.serialization.Lifecycle;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReformerAreaTest {
    @org.junit.jupiter.api.BeforeAll
    @SuppressWarnings("deprecation")
    static void boot() {
        net.minecraft.SharedConstants.tryDetectVersion();
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(),
                    java.util.List.of(), java.util.List.of(), java.util.Map.of());
        if (net.neoforged.fml.ModList.get() == null)
            net.neoforged.fml.ModList.of(java.util.List.of(), java.util.List.of());
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private record Point(int x, int z) {}

    // Independent reference: enumerate blocks in the disk, group by native quarter column,
    // then apply the original X-major traversal and a random loaded/mismatched mask.
    @Test void allOffsetsRadiiAndNegativeChunkEdges() {
        var random = new Random(483);
        for (int cx = -8; cx <= 7; cx++) for (int cz = -8; cz <= 7; cz++) {
            var pos = new BlockPos(cx, 83, cz);
            for (int r = 1; r <= 16; r++) {
                var area = new ReformerArea(pos, r);
                assertTrue(area.size() >= 1 && area.size() <= 9);
                assertTrue(area.matches(pos.above(), r));
                assertFalse(area.matches(pos.east(), r));
                assertFalse(area.matches(pos, r + 1));
                var points = new java.util.HashSet<Point>();
                for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                    if (x * x + z * z <= r * r)
                        points.add(new Point(Math.floorDiv(cx + x, 4), Math.floorDiv(cz + z, 4)));
                }
                var ordered = points.stream().sorted(java.util.Comparator.comparingInt(Point::x)
                        .thenComparingInt(Point::z)).toList();
                int[] masks = new int[area.size()];
                for (int i = 0; i < masks.length; i++) masks[i] = area.mask(i);
                check(area, masks, ordered);
                for (int i = 0; i < masks.length; i++) masks[i] &= random.nextBoolean() ? 0 : random.nextInt();
                var eligible = new ArrayList<Point>();
                for (var p : ordered) for (int i = 0; i < masks.length; i++) {
                    if (Math.floorDiv(p.x, 4) == area.chunkX(i) && Math.floorDiv(p.z, 4) == area.chunkZ(i)
                            && (masks[i] & (1 << ((p.x & 3) + 4 * (p.z & 3)))) != 0) eligible.add(p);
                }
                check(area, masks, eligible);
            }
        }
    }

    private static void check(ReformerArea area, int[] masks, List<Point> expected) {
        int count = 0;
        for (int mask : masks) count += Integer.bitCount(mask);
        assertEquals(expected.size(), count);
        for (int i = 0; i < count; i++) {
            var chosen = area.select(masks, i);
            assertEquals(expected.get(i), new Point(area.chunkX(chosen.chunk()) * 4 + chosen.x(),
                    area.chunkZ(chosen.chunk()) * 4 + chosen.z()));
        }
    }

    private static Biome biome() {
        return new Biome.BiomeBuilder().temperature(0.5f).downfall(0.1f)
                .specialEffects(new BiomeSpecialEffects.Builder().fogColor(0).skyColor(0)
                        .waterColor(0).waterFogColor(0).build())
                .mobSpawnSettings(MobSpawnSettings.EMPTY)
                .generationSettings(BiomeGenerationSettings.EMPTY).build();
    }

    @Test void nativePalettesChangeOnlySelectedColumnAndOnlyDirtySections() {
        var registry = new MappedRegistry<>(Registries.BIOME, Lifecycle.stable());
        Registry.register(registry, Biomes.PLAINS, biome());
        Registry.register(registry, Biomes.DESERT, biome());
        registry.freeze();
        var plains = registry.getHolderOrThrow(Biomes.PLAINS);
        var desert = registry.getHolderOrThrow(Biomes.DESERT);
        var sections = new LevelChunkSection[24];
        for (int i = 0; i < sections.length; i++) sections[i] = new LevelChunkSection(registry);
        assertEquals(0, ReformerArea.different(sections, 65535, Biomes.PLAINS));
        assertEquals(0xb83f, ReformerArea.different(sections, 0xb83f, Biomes.DESERT));

        var chosen = new ReformerArea.Column(0, 1, 3);
        for (int i : new int[]{0, 11, 23}) {
            sections[i].fillBiomesFromNoise((x,y,z,s) ->
                    (x == -7 && z == -9 && (y & 3) == 3) || (x == -5 && z == -12) ? desert : plains,
                    null, -8, (i - 4) * 4, -12);
        }
        assertEquals(chosen.bit() | 8, ReformerArea.different(sections, 65535, Biomes.PLAINS));
        for (int i = 0; i < sections.length; i++) {
            var section = sections[i];
            var before = section.getBiomes();
            ReformerArea.replace(section, chosen, Biomes.PLAINS, plains, null, -8, (i - 4) * 4, -12);
            boolean touched = i == 0 || i == 11 || i == 23;
            assertEquals(touched, before != section.getBiomes());
            for (int x = 0; x < 4; x++) for (int z = 0; z < 4; z++) for (int y = 0; y < 4; y++) {
                assertSame(touched && x == 3 && z == 0 ? desert : plains, section.getNoiseBiome(x, y, z));
            }
        }
        assertEquals(8, ReformerArea.different(sections, 65535, Biomes.PLAINS));
        assertEquals(0, ReformerArea.different(sections, chosen.bit(), Biomes.PLAINS));
    }
}
