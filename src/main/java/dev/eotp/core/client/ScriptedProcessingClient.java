package dev.eotp.core.client;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.processing.scripted.ProcessingRegistry;
import com.direwolf20.justdirethings.client.blockentityrenders.baseber.GooBlockRender_Base;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
@EventBusSubscriber(modid=EOTPCore.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ScriptedProcessingClient {
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        ProcessingRegistry.goos().forEach(d -> event.registerBlockEntityRenderer(d.entityType, GooBlockRender_Base::new));
    }
}
