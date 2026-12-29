package dev.eotp.core.taiga;
import dev.eotp.core.EOTPCore;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.*;
@EventBusSubscriber(modid = EOTPCore.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TaigaClient {
    @SubscribeEvent public static void extensions(RegisterClientExtensionsEvent event) {
        for (var fluid : TaigaFluids.ENTRIES) event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return EOTPCore.id("taiga/molten_still/" + fluid.material); }
            @Override public ResourceLocation getFlowingTexture() { return EOTPCore.id("taiga/molten_flow/" + fluid.material); }
            @Override public int getTintColor() { return 0xFFFFFFFF; }
        }, fluid.type.get());
    }
}
