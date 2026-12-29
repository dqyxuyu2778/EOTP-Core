package dev.eotp.core.botanical;

import dev.eotp.core.EOTPCore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import velrondevs.botania.api.BotaniaClientCapabilities;
import velrondevs.botania.api.block_entity.BindableSpecialFlowerBlockEntity.BindableFlowerWandHud;
import velrondevs.botania.client.render.block_entity.SpecialFlowerBlockEntityRenderer;
import velrondevs.botania.common.helper.ItemNBTHelper;

public final class ManaDeviceClient {
    private ManaDeviceClient() {}
    private static final ModelResourceLocation CORE =
            ModelResourceLocation.standalone(EOTPCore.id("block/underworld_mana_spreader_core"));
    private static final ModelResourceLocation FRAME =
            ModelResourceLocation.standalone(EOTPCore.id("block/underworld_mana_spreader_scaffolding"));

    static void register(IEventBus bus) {
        // Botania registers this predicate per item, so inheriting its model alone is insufficient.
        bus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() ->
                ItemProperties.register(ManaDevices.POOL.get().asItem(), ResourceLocation.fromNamespaceAndPath("botania","full"),
                        (stack, level, entity, seed) -> ItemNBTHelper.getBoolean(stack, "RenderFull", false) ? 1F : 0F)));
        bus.addListener((ModelEvent.RegisterAdditional event) -> {
            event.register(CORE);
            event.register(FRAME);
        });
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(BotanicalContent.FLOWER_ENTITY.get(), SpecialFlowerBlockEntityRenderer::new);
            if (ModList.get().isLoaded("create_optical"))
                event.registerBlockEntityRenderer(GammaFlowers.TYPE.get(), SpecialFlowerBlockEntityRenderer::new);
        });
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(BotaniaClientCapabilities.WAND_HUD, BotanicalContent.FLOWER_ENTITY.get(),
                    (flower, unused) -> new BindableFlowerWandHud<>(flower));
            if (ModList.get().isLoaded("create_optical"))
                event.registerBlockEntity(BotaniaClientCapabilities.WAND_HUD, GammaFlowers.TYPE.get(),
                        (flower, unused) -> new BindableFlowerWandHud<>(flower));
        });
    }

    public static BakedModel model(boolean frame) {
        return Minecraft.getInstance().getModelManager().getModel(frame ? FRAME : CORE);
    }
}
