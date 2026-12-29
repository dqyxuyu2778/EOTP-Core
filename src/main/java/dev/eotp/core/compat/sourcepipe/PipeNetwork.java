package dev.eotp.core.compat.sourcepipe;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import dev.eotp.core.compat.aurora.SpecialSource;
import dev.eotp.core.compat.aurora.SpecialSourcePort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/** A single-type, single-threaded reservoir. Lifetime is limited to its current loaded topology. */
final class PipeNetwork {
    record Port(PipeStore node, int face, PipeMode mode, ISourceCap handler) {}
    private record Demand(Port port, int amount) {}

    private final List<PipeStore> nodes;
    private final List<Port> pulls = new ArrayList<>();
    private final List<Port> pushes = new ArrayList<>();
    private final List<Demand> demands = new ArrayList<>();
    private final List<SpecialSource> kinds = new ArrayList<>();
    private final BooleanSupplier valid;
    private final long capacity;
    private final boolean sealed;

    private long amount;
    private SpecialSource type, lastMoved;
    private int pullCursor, pushCursor, kindCursor;
    private boolean busy;

    PipeNetwork(List<PipeStore> members, List<Port> ports, BooleanSupplier valid) {
        if (members.isEmpty()) throw new IllegalArgumentException("Empty network");
        nodes = List.copyOf(members);
        this.valid = valid;
        capacity = (long) nodes.size() * SourcePipe.CAPACITY;
        String id = null;
        for (PipeStore n : nodes) {
            if (n.amount() == 0) continue;
            if (id != null && !id.equals(n.id())) throw new IllegalArgumentException("Mixed shares");
            id = n.id();
            amount += n.amount();
        }
        type = PipeStore.parse(id);
        sealed = id != null && type == null && !PipeStore.ORDINARY.equals(id);
        // Multiple large-jar members can expose the same handler. An active pull target is
        // never also a sink. Each physical PULL side retains its own one-tick allowance.
        Set<ISourceCap> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Port p : ports) if (p.mode == PipeMode.PULL) {
            pulls.add(p);
            seen.add(p.handler);
        }
        for (Port p : ports) if (p.mode.output && seen.add(p.handler)) pushes.add(p);
    }

    boolean available() { return !busy && !sealed && valid.getAsBoolean(); }
    boolean busy() { return busy; }
    boolean sealed() { return sealed; }
    SpecialSource kind() { return type; }
    SpecialSource displayKind() { return amount == 0 ? lastMoved : type; }
    long amount() { return amount; }
    long capacity() { return capacity; }
    int fill() { return (int) Math.ceilDiv(amount, nodes.size()); }
    static int asInt(long value) { return Math.clamp(value, 0, Integer.MAX_VALUE); }

    int external(PipeStore owner, int face, SpecialSource key, long requested, boolean insert, boolean simulate) {
        if (!available() || requested <= 0 || (amount > 0 && type != key)) return 0;
        int moved = asInt(Math.min(requested, insert ? capacity - amount : amount));
        if (moved == 0 || simulate) return moved;
        busy = true;
        try {
            change(owner, face, key, insert ? moved : -moved);
            publish();
            return moved;
        } finally {
            busy = false;
        }
    }

    // No dependent callback occurs between a confirmed external amount and this local change.
    private void change(PipeStore node, int face, SpecialSource key, int delta) {
        lastMoved = key;
        amount += delta;
        type = amount == 0 ? null : key;
        node.record(key, face, delta);
    }

    private void publish() {
        int each = (int) (amount / nodes.size());
        int remainder = (int) (amount % nodes.size());
        String key = PipeStore.id(type);
        for (int i = 0; i < nodes.size(); i++) nodes.get(i).assign(key, each + (i < remainder ? 1 : 0));
    }

    void tick() {
        if (!available() || (pulls.isEmpty() && (pushes.isEmpty() || amount == 0))) return;
        long before = amount;
        SpecialSource initial = type;
        busy = true;
        try {
            pull();
            if (amount > 0 && !pushes.isEmpty() && valid.getAsBoolean()) push();
        } finally {
            try {
                if (before != amount || initial != type) publish();
            } finally {
                demands.clear();
                kinds.clear();
                busy = false;
            }
        }
    }

    private void pull() {
        int count = pulls.size();
        int start = pullCursor;
        boolean rotated = false;
        for (int i = 0; i < count && amount < capacity && valid.getAsBoolean(); i++) {
            int index = (start + i) % count;
            Port port = pulls.get(index);
            int room = (int) Math.min(SourcePipe.PULL, capacity - amount);
            boolean moved = amount == 0 ? choose(port, room) : pullOne(port, type, room);
            if (moved && !rotated) {
                pullCursor = (index + 1) % count;
                rotated = true;
            }
        }
    }

    private boolean choose(Port port, int room) {
        if (!(port.handler instanceof SpecialSourcePort typed)) return pullOne(port, null, room);
        kinds.clear();
        // Some ports expose multiple kinds but kind() is always null.
        typed.forEachSpecial((k, n) -> { if (k != null && n > 0 && !kinds.contains(k)) kinds.add(k); });
        if (port.handler.getSource() > 0 || kinds.isEmpty()) kinds.add(null);
        int count = kinds.size();
        for (int i = 0; i < count && valid.getAsBoolean(); i++) {
            int slot = (kindCursor + i) % count;
            if (pullOne(port, kinds.get(slot), room)) {
                kindCursor = (slot + 1) % count;
                return true;
            }
        }
        return false;
    }

    private boolean pullOne(Port port, SpecialSource key, int room) {
        int offered = Ports.extract(port.handler, key, room, true);
        if (offered == 0 || !valid.getAsBoolean()) return false;
        int taken = Ports.extract(port.handler, key, offered, false);
        if (taken <= 0) return false;
        change(port.node, port.face, key, taken);
        return true;
    }

    private void push() {
        int count = pushes.size();
        for (int i = 0; i < count && valid.getAsBoolean(); i++) {
            Port port = pushes.get((pushCursor + i) % count);
            int fit = Ports.insert(port.handler, type, asInt(amount), true);
            if (fit > 0) demands.add(new Demand(port, fit));
        }
        // Settle small requests first. Stable sorting plus a rotating head shares odd units.
        demands.sort(Comparator.comparingInt(Demand::amount));
        for (int i = 0; i < demands.size() && amount > 0 && valid.getAsBoolean(); i++) {
            Demand d = demands.get(i);
            int quota = asInt(Math.ceilDiv(amount, demands.size() - i));
            int accepted = Ports.insert(d.port.handler, type, Math.min(d.amount, quota), false);
            if (accepted > 0) change(d.port.node, d.port.face, type, -accepted);
        }
        if (!demands.isEmpty()) pushCursor = (pushCursor + 1) % count;
    }
}
