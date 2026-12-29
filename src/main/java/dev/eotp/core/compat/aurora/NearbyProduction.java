package dev.eotp.core.compat.aurora;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Shared cadence, yield and spherical search for the steam and fermentation links. */
public final class NearbyProduction {
    public static final int AMOUNT = 20;
    public static final int PERIOD = 20;
    public static final int RADIUS = 8;

    static boolean due(long time, int stored, int capacity) {
        return time % PERIOD == 0 && stored < capacity;
    }

    static boolean inRange(BlockPos origin, BlockPos pos) {
        return origin.distSqr(pos) <= RADIUS * RADIUS;
    }

    static boolean any(ServerLevel level, BlockPos origin, Predicate<BlockEntity> active) {
        int minX = SectionPos.blockToSectionCoord(origin.getX() - RADIUS);
        int maxX = SectionPos.blockToSectionCoord(origin.getX() + RADIUS);
        int minZ = SectionPos.blockToSectionCoord(origin.getZ() - RADIUS);
        int maxZ = SectionPos.blockToSectionCoord(origin.getZ() + RADIUS);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values()) {
                    BlockPos pos = entity.getBlockPos();
                    if (!entity.isRemoved() && inRange(origin, pos) && level.shouldTickBlocksAt(pos)
                            && active.test(entity)) return true;
                }
            }
        }
        return false;
    }

    private NearbyProduction() {}
}
