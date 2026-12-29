package dev.eotp.core.integration.fruit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;

/**
 * One decoration pass on the owning chunk. Keep the fruit biome on both banks,
 * but ask the vanilla Overworld climate table which of its columns are rivers.
 * The replacement state and the placement are supplied by KubeJS data.
 */
final class FruitRiverFeature extends Feature<BlockStateConfiguration> {
    FruitRiverFeature() {
        super(BlockStateConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<BlockStateConfiguration> context) {
        WorldGenLevel level = context.level();
        if (!level.getLevel().dimension().equals(FruitRealm.FRUIT)) return false;
        BlockState juice = context.config().state;
        if (juice.getFluidState().isEmpty() || !juice.getFluidState().isSource() || juice.is(Blocks.WATER)) {
            return false;
        }
        var sampler = level.getLevel().getChunkSource().randomState().sampler();
        var overworld = level.registryAccess().registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                .getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD).parameters();
        int surface = context.chunkGenerator().getSeaLevel() - 1;
        int qy = QuartPos.fromBlock(surface);
        return fill(level, new ChunkPos(context.origin()), surface, juice, (qx, qz) -> {
            var biome = overworld.findValue(sampler.sample(qx, qy, qz));
            return biome.is(Biomes.RIVER) || biome.is(Biomes.FROZEN_RIVER);
        });
    }

    @FunctionalInterface
    interface RiverMask {
        boolean contains(int quartX, int quartZ);
    }

    static boolean fill(WorldGenLevel level, ChunkPos chunk, int y, BlockState juice, RiverMask river) {
        int minY = level.getMinBuildHeight();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean filled = false;
        // Query the climate sampler at most once per wet 4x4 quart; never touch neighbours.
        int tested = 0, rivers = 0;
        for (int dz = 0; dz < 16; dz++) {
            for (int dx = 0; dx < 16; dx++) {
                int x = chunk.getBlockX(dx), z = chunk.getBlockZ(dz);
                if (level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) != y + 1) continue;
                pos.set(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (!state.is(Blocks.WATER)) continue;
                int bit = 1 << ((dz >> 2) * 4 + (dx >> 2));
                if ((tested & bit) == 0) {
                    tested |= bit;
                    if (river.contains(QuartPos.fromBlock(x), QuartPos.fromBlock(z))) rivers |= bit;
                }
                if ((rivers & bit) == 0) continue;
                // Stop at the first solid bed, aquatic block or other fluid. Never refill on tick.
                while (state.is(Blocks.WATER) && state.getFluidState().isSource()) {
                    filled |= level.setBlock(pos, juice, Block.UPDATE_CLIENTS);
                    if (pos.getY() <= minY) break;
                    state = level.getBlockState(pos.move(0, -1, 0));
                }
            }
        }
        return filled;
    }
}
