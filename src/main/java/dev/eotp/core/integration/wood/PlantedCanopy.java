package dev.eotp.core.integration.wood;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Used only during a sapling growth attempt. No chunk loads, underground roots or partial trunks. */
public final class PlantedCanopy {
    private final Map<BlockPos, BlockState> changes = new LinkedHashMap<>();
    private final WorldGenLevel level;
    private final BlockPos root;

    public PlantedCanopy(WorldGenLevel level, BlockPos root) {
        this.level = level;
        this.root = root;
    }

    public boolean empty(BlockPos pos) {
        if (pos.getY() < root.getY() || level.isOutsideBuildHeight(pos) || !Level.isInSpawnableBounds(pos)
                || changes.containsKey(pos) || !level.hasChunkAt(pos)) return false;
        var block = level.getBlockState(pos);
        if (block.hasBlockEntity() || !block.getFluidState().isEmpty()) return false;
        return block.isAir() || (!block.hasProperty(LeavesBlock.PERSISTENT) && block.is(BlockTags.REPLACEABLE_BY_TREES))
                || (block.is(BlockTags.LEAVES) && !block.getOptionalValue(LeavesBlock.PERSISTENT).orElse(true));
    }

    public void add(BlockPos pos, BlockState state) {
        changes.put(pos.immutable(), state);
    }

    public boolean plant() {
        if (!changes.containsKey(root) || !changes.get(root).is(BlockTags.LOGS)) return false;
        // Vanilla distance propagation, limited to the new canopy. A player-placed leaf keeps its state.
        var queue = new ArrayDeque<BlockPos>();
        for (var e : changes.entrySet()) {
            var state = e.getValue();
            if (state.is(BlockTags.LOGS)) queue.add(e.getKey());
            if (state.getBlock() instanceof LeavesBlock)
                e.setValue(state.setValue(LeavesBlock.PERSISTENT, false).setValue(LeavesBlock.DISTANCE, 7));
        }
        Direction[] around = Direction.values();
        while (!queue.isEmpty()) {
            var p = queue.remove();
            int next = 1 + changes.get(p).getOptionalValue(LeavesBlock.DISTANCE).orElse(0);
            if (next >= 7) continue;
            for (var dir : around) {
                var np = p.relative(dir);
                var state = changes.get(np);
                if (state != null && state.getBlock() instanceof LeavesBlock && state.getValue(LeavesBlock.DISTANCE) > next) {
                    changes.put(np, state.setValue(LeavesBlock.DISTANCE, next));
                    queue.add(np);
                }
            }
        }
        // Do not leave floating leaves beyond vanilla log support.
        for (var e : changes.entrySet()) {
            if (e.getValue().getBlock() instanceof LeavesBlock && e.getValue().getValue(LeavesBlock.DISTANCE) == 7) continue;
            level.setBlock(e.getKey(), e.getValue(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        return true;
    }
}
