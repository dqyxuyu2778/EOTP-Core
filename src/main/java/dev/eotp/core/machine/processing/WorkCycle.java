package dev.eotp.core.machine.processing;

import com.lowdragmc.lowdraglib2.syncdata.IPersistedSerializable;
import com.lowdragmc.lowdraglib2.syncdata.annotation.Persisted;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * One unit of server-owned work per independent lane. The owner still resolves a native
 * recipe and validates its inputs, output and payment before advancing. A completed
 * reservation stays complete until the owner successfully commits it.
 *
 * The LDLib2 persisted fields are also used in block update tags. Only start/pause/resume/
 * commit need a world update. Menus subscribe separately via MachineUiSync.
 */
public final class WorkCycle implements IPersistedSerializable {
    @Persisted(key = "Progress") private double progress;
    @Persisted(key = "Duration") private int duration;
    @Persisted(key = "Running") private boolean running;

    public double progress() { return progress; }
    public int ticks() { return (int) progress; }
    public int duration() { return duration; }
    public boolean running() { return running; }
    public boolean complete() { return duration > 0 && progress >= duration; }

    public void clear() {
        progress = 0;
        duration = 0;
        running = false;
    }

    /** Existing compact integer saves (AE lanes, extractor, drill and fusion). */
    public void restore(double saved) {
        clear();
        if (Double.isFinite(saved) && saved > 0) progress = Math.min(saved, Integer.MAX_VALUE);
    }

    /** Reserve a single batch after its resources have been withdrawn. */
    public void reserve(int total) {
        if (total <= 0 || duration > 0) throw new IllegalStateException("Invalid or duplicate work reservation");
        progress = 0;
        duration = total;
        running = true;
    }

    /** Returns only the change of state, so a paused chunk does not broadcast every tick. */
    public boolean setRunning(boolean enabled) {
        boolean next = enabled && duration > 0;
        if (next == running) return false;
        running = next;
        return true;
    }

    /** Returns true just when a prepaid tick was advanced. No extra work while blocked. */
    public boolean tickReserved() {
        if (!running || complete()) return false;
        progress = next(progress, 1, duration);
        return true;
    }

    /** Quote only the steps that fit this cycle before asking an AE grid to pay. */
    public int quote(int total, int speed) {
        return Math.max(0, Math.min(speed, total - ticks()));
    }

    /** An externally clocked operation. Call only after a successful payment. */
    public boolean advance(int total, double rate) {
        progress = next(progress, rate, total);
        duration = total;
        running = true;
        return complete();
    }

    public static double next(double paid, double rate, int total) {
        if (total <= 0 || !(rate > 0) || !Double.isFinite(rate) || !(paid >= 0) || !Double.isFinite(paid))
            throw new IllegalArgumentException("Invalid work amount");
        return Math.min(total, paid + rate);
    }

    public int permille(int total) {
        return total <= 0 ? 0 : Math.clamp((int) (1000d * progress / total), 0, 1000);
    }

    public float projected(long sinceSync, float partial) {
        if (duration <= 0) return 0;
        double extra = running ? Math.max(0, sinceSync) + (double)partial : 0;
        return (float) Math.clamp((progress + extra) / duration, 0d, 1d);
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.merge(serializeNBT(registries));
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        clear();
        deserializeNBT(registries, tag);
        // 0.0.250 used Elapsed for the two prepaid machines and Progress for the infuser.
        if (!tag.contains("Progress", Tag.TAG_ANY_NUMERIC)) progress = tag.getInt("Elapsed");
        duration = Math.max(0, duration);
        if (duration == 0) running = false;
        progress = Double.isFinite(progress) ? Math.clamp(progress, 0d, duration > 0 ? duration : Integer.MAX_VALUE) : 0;
    }

    /** World-time rituals continue measuring against their original absolute timestamp. */
    public static boolean due(long now, long start, int ticks) {
        return now >= start && now - start >= ticks;
    }
}
