package dev.eotp.core.integration.voidschool.mixin;
import dev.eotp.core.integration.holy.GreatTrinity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
abstract class SpiritMobMixin {
    @Inject(method="isEffectiveAi",at=@At("RETURN"),cancellable=true)
    private void eotp$spiritPause(CallbackInfoReturnable<Boolean> result) {
        Mob mob=(Mob)(Object)this;
        if(result.getReturnValueZ() && GreatTrinity.paused(mob)) result.setReturnValue(false);
    }
}
