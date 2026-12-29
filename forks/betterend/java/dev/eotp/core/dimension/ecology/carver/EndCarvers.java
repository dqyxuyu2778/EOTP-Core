package dev.eotp.core.dimension.ecology.carver;
import dev.eotp.core.dimension.ForkContent;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class EndCarvers {
    private static final ForkContent.RegistryGroup<WorldCarver<?>> CARVERS = ForkContent.create(Registries.CARVER);
    static {
        CARVERS.register("betterend/end_round_cave", () -> new EndCaveCarver(EndCaveCarverConfiguration.CODEC));
        CARVERS.register("betterend/end_tunnel_cave", () -> new EndTunnelCarver(EndTunnelCarverConfiguration.CODEC));
    }
    public static void register(IEventBus bus) {
        CARVERS.register(bus);
    }
}
