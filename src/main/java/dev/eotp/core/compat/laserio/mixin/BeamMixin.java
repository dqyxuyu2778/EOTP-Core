package dev.eotp.core.compat.laserio.mixin;

import com.direwolf20.laserio.common.blockentities.LaserNodeBE;
import dev.eotp.core.compat.laserio.LaserClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.direwolf20.laserio.common.blockentities.LaserNodeBE", remap = false)
abstract class BeamMixin {
    @Inject(method = "populateRenderList()V", at = @At("RETURN"))
    private void eotp$beams(CallbackInfo ci) {
        LaserClient.beams((LaserNodeBE)(Object)this);
    }
}