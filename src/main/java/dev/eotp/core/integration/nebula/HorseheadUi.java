package dev.eotp.core.integration.nebula;

import dev.eotp.core.EOTPCore;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Lychee owns the category and its input/output slots. Only the decoration is custom. */
@EventBusSubscriber(modid = EOTPCore.MOD_ID)
public final class HorseheadUi {
    private static final ResourceLocation ELEMENTS = ResourceLocation.parse("lychee:ui_element");
    private HorseheadUi() {}

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        // No Lychee class in this subscriber's fields or method descriptors.
        if (ELEMENTS.equals(event.getRegistryKey().location()) && ModList.get().isLoaded("lychee")) {
            HorseheadElement.register();
        }
    }

    @EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT)
    public static final class Client {
        private Client() {}

        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            if (ModList.get().isLoaded("lychee") && ModList.get().isLoaded("ponder")) {
                event.enqueueWork(() -> HorseheadScene.install());
            }
        }
    }
}

