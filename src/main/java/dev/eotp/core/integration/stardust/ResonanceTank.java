package dev.eotp.core.integration.stardust;

import hellfirepvp.astralsorcery.common.lib.LumenAS;
import hellfirepvp.astralsorcery.common.lumen.ILumenHandler;
import hellfirepvp.astralsorcery.common.lumen.Lumen;
import hellfirepvp.astralsorcery.common.lumen.LumenStack;
import hellfirepvp.astralsorcery.common.lumen.capability.LumenHandlerView;
import hellfirepvp.astralsorcery.common.lumen.capability.LumenStackList;
import java.util.EnumSet;
import net.minecraft.core.Direction;

/** One inventory, two views. External callers may only extract, even on the unsided filament path. */
final class ResonanceTank {
    static final int CAPACITY = 4_000;
    private final LumenStackList contents = LumenStackList.create();
    private final Lumen kind;
    private final ILumenHandler internal;
    final ILumenHandler output;

    ResonanceTank(Lumen kind, Runnable changed) {
        this.kind = kind;
        // AS 2.0.3.59 identifies an exhausted copy as NONE before replacing the old entry.
        // Our one-type buffer can clear that stale entry on the native change notification.
        java.util.function.Consumer<Lumen> onChange = current -> {
            if (current == LumenAS.NONE.get()) contents.clear();
            changed.run();
        };
        internal = new LumenHandlerView(contents, EnumSet.allOf(Direction.class), onChange,
                l -> l == kind ? CAPACITY : 0, LumenHandlerView.InputFilter.NO_FILTER, LumenHandlerView.ExtractFilter.NO_FILTER);
        output = new LumenHandlerView(contents, EnumSet.allOf(Direction.class), onChange,
                l -> l == kind ? CAPACITY : 0, LumenHandlerView.InputFilter.NO_INSERT, LumenHandlerView.ExtractFilter.NO_FILTER);
    }

    int amount() {
        return contents.getLumenStack(kind).map(LumenStack::getAmount).orElse(0);
    }

    void restore(int amount) {
        contents.clear();
        if (amount > 0) contents.setLumenStack(LumenStack.of(kind, Math.min(amount, CAPACITY)));
    }

    boolean roomFor(int n) {
        return n > 0 && internal.fill(LumenStack.of(kind, n), ILumenHandler.Action.SIMULATE) == n;
    }

    boolean deposit(int n) {
        if (!roomFor(n)) return false;
        int moved = internal.fill(LumenStack.of(kind, n), ILumenHandler.Action.EXECUTE);
        if (moved == n) return true;
        if (moved > 0) internal.drain(kind, moved, ILumenHandler.Action.EXECUTE);
        return false;
    }
}
