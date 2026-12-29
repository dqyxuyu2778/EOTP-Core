package dev.eotp.forks.edenring;
import dev.eotp.core.dimension.ForkContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
@Mod("edenring")
public final class EdenRingFork {
    public EdenRingFork(IEventBus bus) {
        ForkContent.attach(bus,"edenring");
    }
}
