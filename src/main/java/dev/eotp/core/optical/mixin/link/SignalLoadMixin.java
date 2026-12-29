package dev.eotp.core.optical.mixin.link;

import dev.eotp.core.optical.LensBeam;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamSignal;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=BeamSignal.class,remap=false)
public abstract class SignalLoadMixin {
    // 0.4.2 stores Messages inside BeamSignal but reads them at the parent level.
    // Only recover a registered optical lens. Leave normal modulator data alone.
    @Inject(method="read",at=@At("RETURN"),cancellable=true)
    private static void eotp$restore(CompoundTag tag,CallbackInfoReturnable<BeamSignal> cir) {
        BeamSignal original = cir.getReturnValue();
        BeamSignal repaired = LensBeam.restored(tag,original,null);
        if (original != repaired) cir.setReturnValue(repaired);
    }
}
