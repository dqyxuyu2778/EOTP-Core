package dev.eotp.core.taiga;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ArditeWorldgenTest {
    @Test void matchesLegacyGeneratorOrderingIncludingVeinRandomDraws() {
        for (long seed : new long[] {0, 1, 19791226L, -91L, Long.MAX_VALUE}) {
            var nativeRandom = new LegacyRandomSource(seed);
            var legacyRandom = new Random(seed);
            List<BlockPos> actual = new ArrayList<>();
            ArditeWorldgen.generateCandidates(nativeRandom, -32, 80, pos -> {
                actual.add(pos);
                // Stand-in for a native vein: consume a variable number of RNG calls.
                int draws = nativeRandom.nextInt(7);
                for (int n = 0; n < draws; n++) nativeRandom.nextDouble();
            });
            List<BlockPos> expected = new ArrayList<>();
            // Independent reference transcription of upstream's two pos.add(...) calls.
            for (int i = 0; i < 20; i += 2) {
                var upper = new BlockPos(-32, 32, 80)
                    .offset(legacyRandom.nextInt(16), legacyRandom.nextInt(64), legacyRandom.nextInt(16));
                expected.add(upper);
                int draws = legacyRandom.nextInt(7);
                for (int n = 0; n < draws; n++) legacyRandom.nextDouble();
                var full = new BlockPos(-32, 0, 80)
                    .offset(legacyRandom.nextInt(16), legacyRandom.nextInt(128), legacyRandom.nextInt(16));
                expected.add(full);
                draws = legacyRandom.nextInt(7);
                for (int n = 0; n < draws; n++) legacyRandom.nextDouble();
            }
            assertEquals(expected, actual, "legacy placement sequence for seed " + seed);
            assertEquals(legacyRandom.nextLong(), nativeRandom.nextLong(), "no extra RNG draws");
        }
    }

    @Test void preservesOriginalAttemptCountAndHeightBands() {
        assertEquals(5, ArditeWorldgen.VEIN_SIZE);
        for (int seed = 0; seed < 100; seed++) {
            List<BlockPos> positions = new ArrayList<>();
            ArditeWorldgen.generateCandidates(new LegacyRandomSource(seed), 16, -48, positions::add);
            assertEquals(20, positions.size());
            for (int i = 0; i < positions.size(); i++) {
                var pos = positions.get(i);
                assertTrue(pos.getX() >= 16 && pos.getX() < 32);
                assertTrue(pos.getZ() >= -48 && pos.getZ() < -32);
                assertTrue(pos.getY() >= (i % 2 == 0 ? 32 : 0));
                assertTrue(pos.getY() < (i % 2 == 0 ? 96 : 128));
            }
        }
    }
}
