package dev.eotp.forks.betternether;
import dev.eotp.core.dimension.ForkContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
@Mod("betternether")
public final class BetterNetherFork {
    public BetterNetherFork(IEventBus bus) {
        ForkContent.attach(bus,"betternether");
    }
}
