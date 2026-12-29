package dev.eotp.core.compat.aurora;

import com.hollingsworth.arsnouveau.api.source.AbstractSourceMachine;
import com.hollingsworth.arsnouveau.common.capability.SourceStorage;

/** Legacy callers see only the ordinary channel. All source types share one physical tank. */
public final class AuroraTank extends SourceStorage implements SpecialSourcePort {
    private final AbstractSourceMachine owner;
    // Ars CreativeSourceJarTile exposes this capacity and never depletes on extraction.
    public static final int CREATIVE_CAPACITY = 1_000_000;
    private final boolean generator;
    private final boolean creative;
    private int specialAmount;
    private SpecialSource kind;
    public AuroraTank(AbstractSourceMachine owner,boolean generator) {
        this(owner, generator, null);
    }
    public static AuroraTank creative(AbstractSourceMachine owner, SpecialSource type) {
        return new AuroraTank(owner, false, java.util.Objects.requireNonNull(type));
    }
    private AuroraTank(AbstractSourceMachine owner, boolean generator, SpecialSource fixed) {
        // The Ars channel carries ordinary source only. A typed creator has no ordinary I/O.
        super(fixed != null ? CREATIVE_CAPACITY : generator ? 20000 : 10000,
                generator || fixed != null ? 0 : 10000, fixed != null ? 0 : 10000);
        this.owner = owner;
        this.generator = generator;
        this.creative = fixed != null;
        this.kind = fixed;
        this.specialAmount = creative ? CREATIVE_CAPACITY : 0;
    }
    public int aurora() { return kind == SpecialSource.AURORIAN ? specialAmount : 0; }
    public boolean acceptsExternalAurora() { return acceptsExternalSpecial(); }
    public int receiveAurora(long amount, boolean simulate) { return receive(SpecialSource.AURORIAN, amount, simulate); }
    public int extractAurora(long amount, boolean simulate) { return extract(SpecialSource.AURORIAN, amount, simulate); }
    public void restore(long amount) { restore(SpecialSource.AURORIAN, amount); }

    public int specialAmount() { return specialAmount; }
    public SpecialSource kind() { return kind; }
    public boolean acceptsExternalSpecial() { return !generator && !creative; }
    public int physicalCapacity() { return capacity; }
    public void restore(SpecialSource type, long amount) {
        if (creative) return; // The block state owns the type even on component or NBT reload.
        specialAmount = source == 0 && type != null ? (int)Math.clamp(amount, 0, capacity) : 0;
        kind = specialAmount == 0 ? null : type;
    }
    @Override public int getSourceCapacity() { return generator || specialAmount > 0 ? 0 : capacity; }
    @Override public int receiveSource(int amount, boolean simulate) {
        return specialAmount > 0 || generator ? 0 : super.receiveSource(amount, simulate);
    }
    @Override public void setSource(int amount) {
        if (specialAmount == 0 && !generator) super.setSource(amount);
    }
    public int receive(SpecialSource type, long amount, boolean simulate) {
        if (creative || type == null || source != 0 || kind != null && kind != type) return 0;
        int moved = (int)Math.clamp(amount, 0, capacity - specialAmount);
        if (moved > 0 && !simulate) {
            kind = type;
            specialAmount += moved;
            onContentsChanged();
        }
        return moved;
    }
    public int extract(SpecialSource type, long amount, boolean simulate) {
        if (type == null || kind != type) return 0;
        if (creative) return (int)Math.clamp(amount, 0, Integer.MAX_VALUE);
        int moved = (int)Math.clamp(amount, 0, specialAmount);
        if (moved > 0 && !simulate) {
            specialAmount -= moved;
            if (specialAmount == 0) kind = null;
            onContentsChanged();
        }
        return moved;
    }
    @Override public void onContentsChanged() {
        if(owner!=null && owner.getLevel()!=null) owner.updateBlock();
    }
}
