// SPDX-License-Identifier: MIT
// Adapted from SlimeKnights/TinkersConstruct 1.12 NetherOreGenerator.
// Original license and attribution: META-INF/taiga/ARDITE-NOTICE.txt.
package dev.eotp.core.taiga;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;

/** Original Ardite defaults and placement sequence, using the current native ore generator. */
public final class ArditeWorldgen {
    public static final int RATE = 20;
    public static final int VEIN_SIZE = 5;
    private ArditeWorldgen() {}

    public static void place(FeaturePlaceContext<?> context, int chunkMinX, int chunkMinZ) {
        if (!context.level().getLevel().dimension().equals(Level.NETHER)) return;
        var config = new OreConfiguration(new BlockMatchTest(Blocks.NETHERRACK),
            TaigaContent.block("ardite_ore").defaultBlockState(), VEIN_SIZE);
        generateCandidates(context.random(), chunkMinX, chunkMinZ, pos ->
            Feature.ORE.place(config, context.level(), context.chunkGenerator(), context.random(), pos));
    }

    /**
     * Same interleaved pair and RNG ordering as generateNetherOre in TConstruct 1.12.
     * Invoke the vein immediately: its random draws must precede the next candidate.
     */
    static void generateCandidates(RandomSource random, int chunkMinX, int chunkMinZ, Consumer<BlockPos> place) {
        for (int i = 0; i < RATE; i += 2) {
            place.accept(new BlockPos(chunkMinX + random.nextInt(16),
                32 + random.nextInt(64), chunkMinZ + random.nextInt(16)));
            place.accept(new BlockPos(chunkMinX + random.nextInt(16),
                random.nextInt(128), chunkMinZ + random.nextInt(16)));
        }
    }
}
