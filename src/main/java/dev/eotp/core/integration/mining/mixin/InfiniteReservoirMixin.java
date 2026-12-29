package dev.eotp.core.integration.mining.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * All IP reservoir types, including those read from old region data, use IP's own
 * infinite-well path. Keep stored amount, capacity and per-well flow rate intact.
 */
@Pseudo
@Mixin(targets = "flaxbeard.immersivepetroleum.api.reservoir.Reservoir", remap = false)
abstract class InfiniteReservoirMixin {
    @ModifyReturnValue(method = "isInfinite()Z", at = @At("RETURN"))
    private boolean eotp$unlimited(boolean original) {
        return true;
    }

    @ModifyReturnValue(method = "isEmpty()Z", at = @At("RETURN"))
    private boolean eotp$availableEvenIfPreviouslyDrained(boolean original) {
        return false;
    }

    // Pressure is the finite well's initial blowout, not constant pump output.
    // IP's disconnected pipe and survey read it without checking isInfinite().
    @Inject(method = "getPressure(Lnet/minecraft/world/level/Level;II)F", at = @At("HEAD"), cancellable = true)
    private void eotp$noTransientPressure(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(0F);
    }
}
