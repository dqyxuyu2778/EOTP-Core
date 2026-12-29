package dev.eotp.core.integration.hymn;

import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.world.level.block.entity.BlockEntity;

/** The KubeJS post-tick callback keeps its public name without linking to a machine runtime. */
public final class HymnGate {
    private static volatile Consumer<BlockEntity> tick;
    private HymnGate() {}

    public static void bind(Consumer<BlockEntity> handler) {
        tick = Objects.requireNonNull(handler);
    }

    public static void afterTick(BlockEntity controller) {
        var handler = tick;
        if (handler != null) handler.accept(controller);
    }
}
