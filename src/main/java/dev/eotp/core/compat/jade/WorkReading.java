package dev.eotp.core.compat.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/** A read-only sample of the machine's own work counter. No packet, ticker or second clock. */
public record WorkReading(int ticks, int total, State state) {
    public enum State {
        RUNNING("running"), POWER("power"), BLOCKED("blocked"), PAUSED("paused"), FINISHING("finishing");
        final String key;
        State(String key) { this.key = "jade.eotp_core.work." + key; }
    }

    public WorkReading {
        if (total <= 0 || ticks < 0 || ticks > total || state == null)
            throw new IllegalArgumentException("Invalid machine progress");
    }
    public float fraction() { return (float) ticks / total; }
    public int percent() { return (int)(100L * ticks / total); }
    public Component label() {
        // Reserve the last displayed second for completion, including sub-second recipes.
        int duration = Math.ceilDiv(total, 20);
        int elapsed = ticks == total ? duration : ticks / 20;
        return Component.translatable(state.key, elapsed + " s / " + duration + " s", percent() + "%");
    }
    public CompoundTag save() {
        var tag = new CompoundTag();
        tag.putInt("elapsed", ticks);
        tag.putInt("duration", total);
        tag.putString("state", state.name());
        return tag;
    }
    public static WorkReading read(CompoundTag tag) {
        if (!tag.contains("elapsed", Tag.TAG_INT)) return null;
        int ticks = tag.getInt("elapsed"), total = tag.getInt("duration");
        if (total <= 0 || ticks < 0 || ticks > total) return null;
        String key = tag.getString("state");
        for (var s : State.values()) if (key.equals(s.name())) return new WorkReading(ticks,total,s);
        return null;
    }
}
