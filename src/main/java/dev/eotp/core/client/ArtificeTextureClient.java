package dev.eotp.core.client;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.artifice.AccessoryKind;
import dev.eotp.core.compat.artifice.PotionBullet;
import dev.eotp.core.compat.artifice.WeaponAccessories;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Selects the approved full capsule artwork using the existing gameplay threshold. */
@EventBusSubscriber(modid = EOTPCore.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ArtificeTextureClient {
    private ArtificeTextureClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (!ModList.get().isLoaded("irons_artifice")) return;
        event.enqueueWork(() -> ItemProperties.register(
                WeaponAccessories.ITEMS.get(AccessoryKind.POTION_BULLET).get(),
                EOTPCore.id("potion_full"),
                (stack, level, entity, seed) -> PotionBullet.full(stack) ? 1.0F : 0.0F));
    }
}
