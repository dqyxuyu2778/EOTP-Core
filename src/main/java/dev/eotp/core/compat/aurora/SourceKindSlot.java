package dev.eotp.core.compat.aurora;

import net.minecraft.world.inventory.DataSlot;

public final class SourceKindSlot extends DataSlot {
    private final PortContents contents;
    public SourceKindSlot(PortContents contents) { this.contents=contents; }
    public int get() { return contents.kind()==null ? 0 : contents.kind().jarState; }
    public void set(int ignored) {}
}
