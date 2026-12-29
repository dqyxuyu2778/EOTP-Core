package dev.eotp.core.compat.sourcepipe;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Only loaded pipe entities hold the graph. No level-wide static state or chunk tickets. */
final class PipeGrid {
    private static final Direction[] SIDES = Direction.values();
    private final List<SourcePipeEntity> members;
    private final PipeTopology topology;
    private final PipeNetwork[] networks;
    private final String[] initialKeys;
    private boolean valid = true, running, needsVisuals = true;
    private long lastTick = Long.MIN_VALUE;

    static SourcePipeEntity neighbor(ServerLevel world, BlockPos pos) {
        return world.isLoaded(pos) && world.getBlockEntity(pos) instanceof SourcePipeEntity pipe
                && !pipe.isRemoved() && pipe.present ? pipe : null;
    }

    static PipeGrid get(ServerLevel world, SourcePipeEntity origin) {
        var old = origin.grid;
        if (old != null && old.valid) return old;
        if (origin.building || old != null && old.running) return null;
        List<SourcePipeEntity> nodes = new ArrayList<>();
        Map<BlockPos, Integer> index = new HashMap<>();
        int marked = 0;
        nodes.add(origin);
        index.put(origin.getBlockPos(), 0);
        try {
            for (int i = 0; i < nodes.size(); i++) {
                var pipe = nodes.get(i);
                if (pipe.building || pipe.grid != null && pipe.grid.running || pipe.cluster != null && pipe.cluster.busy()) return null;
                pipe.building = true;
                marked++;
                for (Direction direction : SIDES) {
                    if (pipe.mode(direction) == PipeMode.NONE) continue;
                    var pos = pipe.getBlockPos().relative(direction);
                    if (index.containsKey(pos)) continue;
                    var adjacent = neighbor(world, pos);
                    if (adjacent != null && adjacent.mode(direction.getOpposite()) != PipeMode.NONE) {
                        index.put(pos, nodes.size());
                        nodes.add(adjacent);
                    }
                }
            }
            nodes.sort(Comparator.comparing(SourcePipeEntity::getBlockPos));
            for (int i = 0; i < nodes.size(); i++) index.put(nodes.get(i).getBlockPos(), i);
            for (var pipe : nodes) pipe.invalidateGrid();
            return new PipeGrid(world, nodes, index);
        } finally {
            for (int i = 0; i < marked; i++) nodes.get(i).building = false;
        }
    }

    private PipeGrid(ServerLevel world, List<SourcePipeEntity> nodes, Map<BlockPos, Integer> index) {
        members = nodes;
        int size = nodes.size();
        int[][] edges = new int[size][6];
        for (int i = 0; i < size; i++) {
            Arrays.fill(edges[i], -1);
            var pipe = nodes.get(i);
            for (Direction d : SIDES) {
                Integer j = index.get(pipe.getBlockPos().relative(d));
                if (j != null) edges[i][d.ordinal()] = j;
            }
        }
        topology = new PipeTopology(nodes.stream().map(p -> p.store).toList(), edges);
        networks = new PipeNetwork[topology.groups];
        initialKeys = new String[topology.groups];
        List<List<PipeStore>> stores = new ArrayList<>();
        List<List<PipeNetwork.Port>> endpoints = new ArrayList<>();
        for (int i = 0; i < networks.length; i++) {
            stores.add(new ArrayList<>());
            endpoints.add(new ArrayList<>());
        }
        for (int i = 0; i < size; i++) {
            var pipe = nodes.get(i);
            int group = topology.group[i];
            pipe.pipeMask = topology.masks[i];
            stores.get(group).add(pipe.store);
            lastTick = Math.max(lastTick, pipe.lastTick);
            if (pipe.store.unknown()) continue;
            for (Direction d : SIDES) {
                int f = d.ordinal();
                if (edges[i][f] >= 0 || pipe.mode(d) == PipeMode.NONE) continue;
                ISourceCap cap = pipe.endpoint(world, d);
                if (cap == null || cap instanceof PipeSide) continue;
                topology.masks[i] |= 1 << f;
                endpoints.get(group).add(new PipeNetwork.Port(pipe.store, f, pipe.mode(d), cap));
            }
        }
        for (int i = 0; i < networks.length; i++) {
            var n = new PipeNetwork(stores.get(i), endpoints.get(i), () -> valid);
            networks[i] = n;
            if (!n.sealed() && n.amount() > 0) initialKeys[i] = PipeStore.id(n.kind());
        }
        for (int i = 0; i < size; i++) {
            var pipe = nodes.get(i);
            pipe.grid = this;
            pipe.cluster = networks[topology.group[i]];
        }
    }

    void invalidate() { valid = false; }

    void tick(ServerLevel world) {
        long now = world.getGameTime();
        if (!valid || running || now == lastTick) return;
        lastTick = now;
        running = true;
        try {
            for (var pipe : members) pipe.lastTick = now;
            if (needsVisuals) {
                needsVisuals = false;
                for (int i = 0; i < members.size(); i++) {
                    var pipe = members.get(i);
                    var before = pipe.getBlockState();
                    var state = SourcePipe.withMask(before, topology.masks[i]);
                    if (before != state) world.setBlock(pipe.getBlockPos(), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
            for (var network : networks) if (valid) network.tick();
            topology.route();
            for (var pipe : members) {
                if (pipe.present && !pipe.isRemoved()) pipe.updateDisplay(world, now);
                pipe.store.resetFlow();
            }
            // A previously incompatible boundary can now meet an empty network.
            if (networks.length > 1) {
                for (int i = 0; i < networks.length; i++) {
                    var n = networks[i];
                    if (initialKeys[i] != null && (n.amount() == 0 || !initialKeys[i].equals(PipeStore.id(n.kind())))) {
                        valid = false;
                        break;
                    }
                }
            }
        } finally {
            running = false;
        }
    }
}
