package dev.eotp.forks.betterend;
import dev.eotp.core.dimension.ForkContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
@Mod("betterend")
public final class BetterEndFork {
    public BetterEndFork(IEventBus bus, net.neoforged.fml.ModContainer container) {
        ChorusSettings.register(bus, container);
        ForkContent.attach(bus,"betterend");
        dev.eotp.core.dimension.PortDimensions.register(bus);
    }
}
