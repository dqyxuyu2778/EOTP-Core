package dev.eotp.core.botanical.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** There is no off switch for the pool/source bridge. The player and item integrations use the common config. */
@Mixin(targets = "velrondevs.botania.integration.arsnouveau.ArsNouveauIntegration", remap = false)
abstract class ArsSourceBridgeMixin {
    @Inject(method = "registerCapabilities", at = @At("HEAD"), cancellable = true)
    private static void eotp$keepSourceSeparate(CallbackInfo callback) {
        callback.cancel();
    }
}
