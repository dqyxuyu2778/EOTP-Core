package dev.eotp.core.compat.sourcepipe;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import dev.eotp.core.compat.aurora.SourceNetworkIdentity;
import dev.eotp.core.compat.aurora.SpecialSource;
import dev.eotp.core.compat.aurora.SpecialSourcePort;
import net.minecraft.core.Direction;

/** A cached capability reference never keeps the previous side's permissions. */
final class PipeSide implements ISourceCap, SpecialSourcePort, SourceNetworkIdentity {
    private final PipeStore owner;
    private final java.util.function.Supplier<PipeNetwork> network;
    private final Direction side;

    PipeSide(PipeStore owner, Direction side, java.util.function.Supplier<PipeNetwork> network) {
        this.network = network;
        this.owner = owner;
        this.side = side;
    }

    private PipeNetwork live() {
        if (owner.mode(side) == PipeMode.NONE) return null;
        PipeNetwork n = network.get();
        return n != null && n.available() ? n : null;
    }

    @Override public Object sourceNetworkIdentity() { return live(); }

    private int transact(SpecialSource key, long amount, boolean input, boolean simulate) {
        PipeMode mode = owner.mode(side);
        if (amount <= 0 || !(input ? mode.input : mode.output)) return 0;
        PipeNetwork n = live();
        return n == null ? 0 : n.external(owner, side.ordinal(), key, amount, input, simulate);
    }

    @Override public int receiveSource(int amount, boolean simulate) { return transact(null, amount, true, simulate); }
    @Override public int extractSource(int amount, boolean simulate) { return transact(null, amount, false, simulate); }
    @Override public boolean canAcceptSource(int n) { return n > 0 && receiveSource(n, true) == n; }
    @Override public boolean canProvideSource(int n) { return n > 0 && extractSource(n, true) == n; }
    @Override public int getMaxReceive() { return owner.mode(side).input ? getSourceCapacity() : 0; }
    @Override public int getMaxExtract() { return owner.mode(side).output ? getSourceCapacity() : 0; }
    @Override public int getSource() {
        var n = live();
        return n == null || n.kind() != null ? 0 : PipeNetwork.asInt(n.amount());
    }
    @Override public int getSourceCapacity() {
        var n = live();
        return n == null || n.kind() != null ? 0 : PipeNetwork.asInt(n.capacity());
    }
    @Override public void setSource(int amount) {} // Network capacity and content cannot be assigned by callers.
    @Override public void setMaxSource(int amount) {}
    @Override public int physicalCapacity() {
        var n = live();
        return n == null ? 0 : PipeNetwork.asInt(n.capacity());
    }
    @Override public SpecialSource kind() {
        var n = live();
        return n == null ? null : n.kind();
    }
    @Override public int specialAmount() {
        var n = live();
        return n == null || n.kind() == null ? 0 : PipeNetwork.asInt(n.amount());
    }
    @Override public boolean acceptsExternalSpecial() {
        var n = live();
        return owner.mode(side).input && n != null && (n.amount() == 0 || n.kind() != null) && n.amount() < n.capacity();
    }
    @Override public int receive(SpecialSource key, long n, boolean simulate) {
        return key == null ? 0 : transact(key, n, true, simulate);
    }
    @Override public int extract(SpecialSource key, long n, boolean simulate) {
        return key == null ? 0 : transact(key, n, false, simulate);
    }
}
