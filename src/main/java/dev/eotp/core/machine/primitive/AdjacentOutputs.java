package dev.eotp.core.machine.primitive;

import java.util.EnumMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import org.jetbrains.annotations.Nullable;

/** One lazy NeoForge cache per enabled output face, scoped to a single block entity. */
final class AdjacentOutputs<T> {
    private final BlockCapability<T, Direction> capability;
    private EnumMap<Direction, BlockCapabilityCache<T, Direction>> faces;

    AdjacentOutputs(BlockCapability<T, Direction> capability) {
        this.capability = capability;
    }

    @Nullable T get(Level level, BlockPos origin, Direction out) {
        if (!(level instanceof ServerLevel server)) {
            var pos = origin.relative(out);
            return level.isLoaded(pos) ? level.getCapability(capability, pos, out.getOpposite()) : null;
        }
        if (faces == null) faces = new EnumMap<>(Direction.class);
        var cache = faces.get(out);
        if (cache == null || cache.level() != server) {
            cache = BlockCapabilityCache.create(capability, server, origin.relative(out), out.getOpposite());
            faces.put(out, cache);
        }
        // NeoForge also invalidates negative lookups when an adjacent chunk loads.
        return cache.getCapability();
    }

    void clear() { faces = null; }
}
