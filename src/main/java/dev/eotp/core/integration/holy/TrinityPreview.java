package dev.eotp.core.integration.holy;

import dev.eotp.core.client.fx.InkMesh;
import dev.eotp.core.client.fx.LiveCuts;
import dev.eotp.core.client.fx.Sight;

/** Uses the very same seven-piece track as the projectile and its collision test. */
public final class TrinityPreview {
    private TrinityPreview() {}

    public static void blade(InkMesh out, Sight view, double frame) {
        LiveCuts.material(out, view, MaterialSlash.BLADE::sample, frame);
    }
}

