package dev.eotp.core.compat.laserio.mixin;

import com.direwolf20.laserio.util.ExtractorCardCache;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import dev.eotp.core.compat.laserio.ArcaneCard;
import dev.eotp.core.compat.laserio.LaserTransfer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.direwolf20.laserio.common.blockentities.LaserNodeBE", remap = false)
abstract class NodeDispatchMixin {
    @Unique private int[] eotp$keyCursors;

    // LaserIO 1.9.11: remainingSleep GETFIELD @ 363 is the dispatch join point,
    // after overClocker check; local 6 = successful cards on this face. Verified by ASM.
    @Inject(method = "extract()V", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lcom/direwolf20/laserio/util/ExtractorCardCache;remainingSleep:I"), require = 1, allow = 1)
    private void eotp$send(CallbackInfo ci, @Local ExtractorCardCache cache,
                           @Local(index = 6) LocalIntRef handled) {
        if (!(cache.cardItem.getItem() instanceof ArcaneCard)) return;
        if (eotp$keyCursors == null) eotp$keyCursors = new int[54];
        if (LaserTransfer.run(cache, eotp$keyCursors)) handled.set(handled.get() + 1);
    }
}