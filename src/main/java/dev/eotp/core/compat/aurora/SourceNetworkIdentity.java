package dev.eotp.core.compat.aurora;

/**
 * Optional view of a sided source handler that shares a physical reservoir with other handlers.
 * Compare non-null identities by reference immediately before a transfer. Never persist this token:
 * disconnection, invalidation or a network split can change it between calls.
 */
public interface SourceNetworkIdentity {
    /** Returns the live reservoir identity, or null if this handler is currently unavailable. */
    Object sourceNetworkIdentity();
}
