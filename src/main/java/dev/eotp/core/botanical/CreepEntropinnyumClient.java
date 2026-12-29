package dev.eotp.core.botanical;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import velrondevs.botania.api.BotaniaClientCapabilities;
import velrondevs.botania.api.block_entity.BindableSpecialFlowerBlockEntity.BindableFlowerWandHud;
import velrondevs.botania.client.render.block_entity.SpecialFlowerBlockEntityRenderer;

final class CreepEntropinnyumClient {
    private CreepEntropinnyumClient() {}

    static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(CreepEntropinnyum.TYPE.get(), SpecialFlowerBlockEntityRenderer::new));
        bus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(BotaniaClientCapabilities.WAND_HUD, CreepEntropinnyum.TYPE.get(),
                        (flower, unused) -> new BindableFlowerWandHud<>(flower)));
    }
}
