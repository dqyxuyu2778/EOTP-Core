package dev.eotp.core.compat.laserio.mixin;

import com.direwolf20.laserio.common.network.data.UpdateCardPayload;
import dev.eotp.core.compat.laserio.ArcaneCardMenu;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.direwolf20.laserio.common.network.handler.PacketUpdateCard", remap = false)
abstract class LegacyEditMixin {
    // Only EditCard can submit an edit for this menu; reject stray unbound legacy updates.
    @Inject(method = "lambda$handle$0", at = @At("HEAD"), cancellable = true)
    private static void eotp$ignoreOldEdit(IPayloadContext context, UpdateCardPayload data, CallbackInfo ci) {
        if (context.player().containerMenu instanceof ArcaneCardMenu) ci.cancel();
    }
}