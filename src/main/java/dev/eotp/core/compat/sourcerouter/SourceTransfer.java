package dev.eotp.core.compat.sourcerouter;

import com.google.common.util.concurrent.RateLimiter;
import com.mojang.logging.LogUtils;
import dev.eotp.core.compat.aurora.SpecialSource;
import dev.eotp.core.compat.aurora.SpecialSourcePort;
import com.hollingsworth.arsnouveau.api.source.ISourceCap;

final class SourceTransfer {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    private static final RateLimiter ORDINARY_WARNINGS = RateLimiter.create(1.0 / 30);
    private static final RateLimiter SPECIAL_WARNINGS = RateLimiter.create(1.0 / 30);

    private SourceTransfer() {}

    static int move(ISourceCap jar, ISourceCap remote, boolean pull, int limit, int regulation, boolean simulate) {
        if (regulation > 0) {
            int stock=remote.getSource()+(remote instanceof SpecialSourcePort typed ? typed.specialAmount() : 0);
            int allowed = pull ? stock - regulation : regulation - stock;
            limit = Math.min(limit, allowed);
        }
        if (limit <= 0) return 0;
        ISourceCap from = pull ? remote : jar;
        ISourceCap to = pull ? jar : remote;
        // Retain the original type even when the last unit leaves a shared jar.
        SpecialSource type = from instanceof SpecialSourcePort sender ? sender.kind() : null;
        int available = extract(from, type, limit, true);
        int requested = receive(to, type, available, true);
        if (simulate || requested == 0) return requested;

        int taken = extract(from, type, requested, false);
        int delivered = receive(to, type, taken, false);
        if (delivered < taken) {
            int refunded = receive(from, type, taken - delivered, false);
            int lost = taken - delivered - refunded;
            if (lost > 0 && (type == null ? ORDINARY_WARNINGS : SPECIAL_WARNINGS).tryAcquire()) {
                LOG.warn("Source router {} {}: extracted={}, transferred={}, refunded={}, lost={}",
                        pull ? "pull" : "push", type == null ? "ars_nouveau:source" : type.id,
                        taken, delivered, refunded, lost);
            }
        }
        return delivered;
    }

    private static int extract(ISourceCap from, SpecialSource type, int amount, boolean simulate) {
        int taken = type == null ? from.extractSource(amount, simulate)
                : ((SpecialSourcePort) from).extract(type, amount, simulate);
        return Math.clamp(taken, 0, amount);
    }

    private static int receive(ISourceCap to, SpecialSource type, int amount, boolean simulate) {
        if (amount == 0) return 0;
        // Refunds use the same sided insertion rules as the forward transfer.
        int accepted = type == null ? to.receiveSource(amount, simulate)
                : to instanceof SpecialSourcePort port ? port.insertExternal(type, amount, simulate) : 0;
        return Math.clamp(accepted, 0, amount);
    }
}
