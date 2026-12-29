package dev.eotp.core.compat.aurora;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.fml.ModList;

/** NuclearCraft reports Rad/t. Never load a neighbour, subtract dose or read player exposure. */
public final class ChunkRadiation {
    public static final int MICRO_RAD = 100, YIELD = 50;
    public static final double THRESHOLD = MICRO_RAD / 1_000_000D;
    static boolean qualifies(double rad) {
        return Double.isFinite(rad) && rad >= THRESHOLD;
    }

    static boolean active(ServerLevel level, BlockPos pos) {
        if (!ModList.get().isLoaded("nuclearcraftneohaul")) return false;
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null && qualifies(NuclearCraft.read(chunk));
    }
    private static final class NuclearCraft {
        static double read(LevelChunk chunk) {
            var source = com.nred.nuclearcraft.radiation.RadiationHelper.getRadiationSource(chunk);
            return source == null ? 0D : source.getRadiationLevel();
        }
    }
    private ChunkRadiation() {}
}
