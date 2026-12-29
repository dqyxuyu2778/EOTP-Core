package dev.eotp.core.integration.revelation.mixin;

import dev.eotp.core.integration.revelation.RevelationClient;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class RitualCloudMixin {
    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void hideRevelationCloudLayer(CallbackInfo callback) {
        if (RevelationClient.directing()) callback.cancel();
    }
}
