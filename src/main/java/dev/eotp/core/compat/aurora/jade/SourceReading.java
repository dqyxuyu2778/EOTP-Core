package dev.eotp.core.compat.aurora.jade;

import dev.eotp.core.compat.aurora.SpecialSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** A snapshot, never a live capability. A zero capacity represents an amount-only view. */
public record SourceReading(SpecialSource kind, int amount, int capacity, Role role) {
    public enum Role { STORAGE, INPUT, OUTPUT, EMPTY_BANK }

    public SourceReading {
        amount = Math.max(0, amount);
        // Never present an insertion limit smaller than the inventory as its total capacity.
        if (capacity < amount) capacity = 0;
    }

    public float fill() {
        return capacity > 0 ? (float) amount / capacity : 0F;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (kind != null) tag.putString("kind", kind.id.toString());
        tag.putInt("amount", amount);
        tag.putInt("capacity", capacity);
        if (role == Role.INPUT) tag.putBoolean("in", true);
        if (role == Role.OUTPUT) tag.putBoolean("out", true);
        return tag;
    }

    public static SourceReading load(CompoundTag tag) {
        var kind = tag.contains("kind") ? SpecialSource.byId(ResourceLocation.tryParse(tag.getString("kind"))) : null;
        if (tag.contains("kind") && kind == null) return null;
        int amount = tag.getInt("amount");
        int capacity = tag.getInt("capacity");
        if (amount < 0 || capacity < 0 || amount == 0 && capacity == 0) return null;
        Role role = tag.getBoolean("in") ? Role.INPUT : tag.getBoolean("out") ? Role.OUTPUT : Role.STORAGE;
        return new SourceReading(kind, amount, capacity, role);
    }
}
