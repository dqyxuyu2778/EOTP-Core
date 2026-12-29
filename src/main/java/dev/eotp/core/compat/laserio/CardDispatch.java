package dev.eotp.core.compat.laserio;

import dev.eotp.core.compat.laserio.CardRule.Cargo;
import dev.eotp.core.compat.laserio.LaserEndpoints.Family;
import dev.eotp.core.compat.laserio.LaserEndpoints.Port;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.function.Supplier;

/** One delivery (or debit awaiting delivery) per native card turn. Endpoints
 * are lazy, discarded immediately after use and never shared across ticks. */
final class CardDispatch {
    record Target(Family family, int channel, CardRule rule, Supplier<Port> resolve) {}
    record Result(ResourceLocation key, int delivered, Cargo remainder, int target, int nextKey) {}

    static Result send(Family family, int channel, CardRule rule, int quantity, boolean exact,
                       int rr, int cursor, int keyCursor, Cargo cargo, Port source, List<Target> destinations) {
        if (quantity < 1 || channel < 0 || channel > 15 || rr < 0 || rr > 2 ||
            destinations.isEmpty() || (cargo == null && source == null)) return null;
        List<ResourceLocation> keys = cargo == null ? source.keys() : List.of(cargo.key());
        for (int k = 0; k < keys.size(); k++) {
            int index = Math.floorMod(keyCursor + k, keys.size());
            var key = keys.get(index);
            if (!rule.accepts(key)) continue;
            int available = cargo == null ? source.available(key, quantity) : Math.min(quantity, cargo.units());
            if (available <= 0 || available > quantity || cargo == null && exact && available != quantity) continue;
            for (int i = 0; i < destinations.size(); i++) {
                int j = Math.floorMod((rr == 0 ? 0 : cursor) + i, destinations.size());
                Target dest = destinations.get(j);
                if (dest.family != family || dest.channel != channel || !dest.rule.accepts(key)) continue;
                Port to = dest.resolve.get();
                // Different pipe faces may expose different wrappers for one live reservoir.
                // Skip aliases before capacity checks, including in enforced round robin.
                if (to == null || source != null && source.sameInventory(to)) continue;
                int space = to.capacity(key, available);
                if (space < 1 || space > available || space < available && (rr == 2 || exact && cargo == null)) {
                    if (rr == 2) break;
                    continue;
                }
                int sent;
                int left;
                if (cargo != null) {
                    sent = to.deliver(key, space);
                    if (sent == 0) {
                        if (rr == 2) break;
                        continue;
                    }
                    left = cargo.units() - sent;
                } else {
                    int[] remainder = {0};
                    sent = source.transferTo(to, key, space, units -> remainder[0] = units);
                    left = remainder[0];
                    if (sent == 0 && left == 0) {
                        if (rr == 2) break;
                        continue;
                    }
                }
                // A partial commit is never retried as a fresh extraction.
                return new Result(key, sent, left > 0 ? new Cargo(key, left) : null,
                    j, cargo == null ? (index + 1) % keys.size() : keyCursor);
            }
        }
        return null;
    }

    private CardDispatch() {}
}