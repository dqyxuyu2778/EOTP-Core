package dev.eotp.core.compat.sourcepipe;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import dev.eotp.core.compat.aurora.SpecialSource;
import dev.eotp.core.compat.aurora.SpecialSourcePort;

/** Handles returned counts, not remainders. Null type means ordinary Ars source. */
final class Ports {
    private Ports() {}

    static int insert(ISourceCap target, SpecialSource type, int requested, boolean simulate) {
        if (requested <= 0 || target == null) return 0;
        int accepted = type == null ? target.receiveSource(requested, simulate)
                : target instanceof SpecialSourcePort typed ? typed.insertExternal(type, requested, simulate) : 0;
        return Math.clamp(accepted, 0, requested);
    }

    static int extract(ISourceCap source, SpecialSource type, int requested, boolean simulate) {
        if (requested <= 0 || source == null) return 0;
        int extracted = type == null ? source.extractSource(requested, simulate)
                : source instanceof SpecialSourcePort typed ? typed.extract(type, requested, simulate) : 0;
        return Math.clamp(extracted, 0, requested);
    }
}
