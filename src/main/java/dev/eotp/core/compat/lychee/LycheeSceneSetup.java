package dev.eotp.core.compat.lychee;

import dev.eotp.core.EOTPCore;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Keep the optional client APIs out of automatic event subscriber signatures. */
@EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT)
public final class LycheeSceneSetup {
    private LycheeSceneSetup() {}

    @SubscribeEvent
    public static void install(FMLClientSetupEvent event) {
        var mods = ModList.get();
        if (mods.isLoaded("lychee") && mods.isLoaded("jei") && mods.isLoaded("ponder")) {
            event.enqueueWork(() -> LycheePages.install());
        }
    }
}
