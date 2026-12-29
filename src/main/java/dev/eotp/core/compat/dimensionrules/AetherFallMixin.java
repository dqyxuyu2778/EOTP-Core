package dev.eotp.core.compat.dimensionrules;

import com.aetherteam.aether.Aether;
import com.aetherteam.aether.AetherConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.config.ModConfigEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Aether.class, remap = false)
abstract class AetherFallMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void eotp$installFallingRule(ModContainer container, IEventBus bus, Dist dist, CallbackInfo ci) {
        bus.addListener(ModConfigEvent.Loading.class, AetherFallMixin::eotp$applyFallingRule);
        bus.addListener(ModConfigEvent.Reloading.class, AetherFallMixin::eotp$applyFallingRule);
    }

    @Unique
    private static void eotp$applyFallingRule(ModConfigEvent event) {
        if (event.getConfig().getSpec() == AetherConfig.SERVER_SPEC) {
            // Aether's own entity tick skips its fall transport with this flag set.
            AetherConfig.SERVER.disable_falling_to_overworld.set(true);
        }
    }
}
