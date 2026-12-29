package dev.eotp.core.optical;

import java.util.Iterator;
import java.util.function.Predicate;

/** Fail closed during grid merges, channel changes, duplicate cards and chunk reloads. */
final class TunnelPolicy {
    private TunnelPolicy() {}
    static <T> T paired(boolean ready, boolean output, short frequency, Iterator<T> outputs, Predicate<T> live) {
        if (!ready || output || frequency == 0 || !outputs.hasNext()) return null;
        T only = outputs.next();
        if (outputs.hasNext() || !live.test(only)) return null;
        return only;
    }
}
