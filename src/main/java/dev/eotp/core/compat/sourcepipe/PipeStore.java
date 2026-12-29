package dev.eotp.core.compat.sourcepipe;

import dev.eotp.core.compat.aurora.SpecialSource;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** Each segment owns exactly one physical share. No network amount is separately persisted. */
final class PipeStore {
    static final String ORDINARY = "ars_nouveau:source";
    private final Runnable dirty;
    private String id;
    private int amount;
    private int modes;

    // Transient flow balance for rendering. Never read from a save or used to debit a source.
    int inMask, outMask;
    long balance;
    SpecialSource lastFlow;

    PipeStore(Runnable dirty) { this.dirty = dirty; }

    int amount() { return amount; }
    String id() { return id; }
    static String id(SpecialSource type) { return type == null ? ORDINARY : type.id.toString(); }
    static SpecialSource parse(String id) {
        return id == null || ORDINARY.equals(id) ? null : SpecialSource.byId(ResourceLocation.tryParse(id));
    }
    SpecialSource type() { return parse(id); }
    boolean unknown() { return amount > 0 && !ORDINARY.equals(id) && type() == null; }
    boolean emptyDefault() { return amount == 0 && modes == 0; }
    int modes() { return modes; }
    void readModes(int bits) { modes = bits & 0xfff; }
    PipeMode mode(Direction side) { return PipeMode.decode(modes >>> (side.ordinal() * 2)); }

    void setMode(Direction side, PipeMode mode) {
        int shift = side.ordinal() * 2;
        int next = (modes & ~(3 << shift)) | mode.ordinal() << shift;
        if (next != modes) { modes = next; dirty.run(); }
    }

    void assign(String key, int count) {
        if (count < 0 || count > SourcePipe.CAPACITY || count > 0 && key == null) throw new IllegalArgumentException();
        String value = count == 0 ? null : key;
        if (amount == count && java.util.Objects.equals(id, value)) return;
        balance += amount - count;
        amount = count;
        id = value;
        dirty.run();
    }

    void record(SpecialSource type, int face, int delta) {
        if (delta == 0) return;
        lastFlow = type;
        if (face >= 0) {
            if (delta > 0) inMask |= 1 << face;
            else outMask |= 1 << face;
        }
        balance += delta;
    }

    void resetFlow() { inMask = outMask = 0; balance = 0; lastFlow = null; }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (amount > 0) {
            tag.putString("id", id);
            tag.putInt("amount", amount);
        }
        if (modes != 0) tag.putInt("modes", modes);
        return tag;
    }

    void load(CompoundTag tag) {
        readModes(tag.getInt("modes"));
        amount = Math.clamp(tag.getInt("amount"), 0, SourcePipe.CAPACITY);
        // Missing declarations stay sealed until the exact ID becomes available again.
        id = amount == 0 ? null : tag.getString("id");
        resetFlow();
    }
}
