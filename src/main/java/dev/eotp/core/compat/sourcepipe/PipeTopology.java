package dev.eotp.core.compat.sourcepipe;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Deterministic multi-source flood fill, then one spanning tree per compatible network. */
final class PipeTopology {
    final int[] group, masks;
    private final int[] order, parent, toParent;
    private final List<PipeStore> stores;
    final int groups;

    PipeTopology(List<PipeStore> nodes, int[][] neighbors) {
        stores = List.copyOf(nodes);
        int size = nodes.size();
        String[] owner = new String[size];
        boolean[] sealed = new boolean[size];
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int i = 0; i < size; i++) {
            owner[i] = nodes.get(i).id();
            sealed[i] = nodes.get(i).unknown();
            if (owner[i] != null && !sealed[i]) queue.addLast(i);
        }
        while (!queue.isEmpty()) {
            int i = queue.removeFirst();
            for (int f = 0; f < 6; f++) {
                int j = neighbors[i][f];
                if (j < 0 || owner[j] != null || !open(nodes, i, f, j)) continue;
                owner[j] = owner[i];
                queue.addLast(j);
            }
        }
        group = new int[size];
        masks = new int[size];
        order = new int[size];
        parent = new int[size];
        toParent = new int[size];
        Arrays.fill(group, -1);
        Arrays.fill(parent, -1);
        int count = 0, next = 0;
        for (int root = 0; root < size; root++) {
            if (group[root] >= 0) continue;
            group[root] = count++;
            queue.addLast(root);
            while (!queue.isEmpty()) {
                int i = queue.removeFirst();
                order[next++] = i;
                if (sealed[i]) continue;
                for (int f = 0; f < 6; f++) {
                    int j = neighbors[i][f];
                    if (j < 0 || sealed[j] || !Objects.equals(owner[i], owner[j]) || !open(nodes, i, f, j)) continue;
                    masks[i] |= 1 << f;
                    if (group[j] >= 0) continue;
                    group[j] = group[i];
                    parent[j] = i;
                    toParent[j] = f ^ 1;
                    queue.addLast(j);
                }
            }
        }
        groups = count;
    }

    private static boolean open(List<PipeStore> nodes, int i, int face, int j) {
        return PipeMode.decode(nodes.get(i).modes() >>> (2 * face)) != PipeMode.NONE
                && PipeMode.decode(nodes.get(j).modes() >>> (2 * (face ^ 1))) != PipeMode.NONE;
    }

    // Flow along an edge is the subtree's net external input minus its net stored increase.
    // A dead spur therefore never pulses merely because a different branch did work.
    void route() {
        for (int k = order.length - 1; k >= 0; k--) {
            int i = order[k];
            if (parent[i] < 0) continue;
            var node = stores.get(i);
            if (node.balance == 0) continue;
            var other = stores.get(parent[i]);
            int face = toParent[i];
            if (node.balance > 0) {
                node.outMask |= 1 << face;
                other.inMask |= 1 << (face ^ 1);
            } else {
                node.inMask |= 1 << face;
                other.outMask |= 1 << (face ^ 1);
            }
            other.balance += node.balance;
        }
    }
}
