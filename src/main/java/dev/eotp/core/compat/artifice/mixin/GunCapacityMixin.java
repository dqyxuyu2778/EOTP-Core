package dev.eotp.core.compat.artifice.mixin;
import dev.eotp.core.compat.artifice.CapacityContext;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo @Mixin(targets="io.redspace.irons_artifice.gun.GunProfile",remap=false)
public abstract class GunCapacityMixin {
 @Inject(method="magazineCapacity",at=@At("RETURN"),cancellable=true)
 private void eotp$capacity(CallbackInfoReturnable<Integer> cir){cir.setReturnValue(CapacityContext.adjust(cir.getReturnValue()));}
}
