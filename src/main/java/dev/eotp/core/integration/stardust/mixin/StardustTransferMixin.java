package dev.eotp.core.integration.stardust.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.eotp.core.integration.stardust.ResonanceFx;
import dev.eotp.core.integration.stardust.StardustLumen;
import hellfirepvp.astralsorcery.common.lumen.Lumen;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import java.util.List;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "hellfirepvp.astralsorcery.common.visual.type.LumenTransferEffect", remap = false)
abstract class StardustTransferMixin {
    @Shadow @Final private Lumen lumen;

    @Inject(method = "playEffect(Lnet/minecraft/util/RandomSource;)V", at = @At("TAIL"))
    private void eotp$stardustTrail(RandomSource random, CallbackInfo ci,
                                   @Local List<Vector3> path, @Local(ordinal = 2) int rate) {
        if (lumen instanceof StardustLumen) ResonanceFx.transfer(path, rate);
    }
}
