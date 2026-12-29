package dev.eotp.core.compat.laserio.mixin;

import com.direwolf20.laserio.common.containers.LaserNodeContainer;
import com.direwolf20.laserio.common.items.CardCloner;
import com.direwolf20.laserio.common.network.data.CopyPasteCardPayload;
import dev.eotp.core.compat.laserio.ArcaneCard;
import dev.eotp.core.compat.laserio.LaserCards;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.direwolf20.laserio.common.network.handler.PacketCopyPasteCard", remap = false)
abstract class ClonerGuardMixin {
    // Upstream copies the entire DataComponentPatch, including any in-flight cargo.
    @Inject(method = "lambda$handle$1", at = @At("HEAD"), cancellable = true)
    private static void eotp$protectCargo(IPayloadContext context, CopyPasteCardPayload data, CallbackInfo ci) {
        if (!(context.player().containerMenu instanceof LaserNodeContainer menu) ||
                data.slot() < 0 || data.slot() >= menu.slots.size()) return;
        var stack = menu.getSlot(data.slot()).getItem();
        var cursor = menu.getCarried();
        if (!(stack.getItem() instanceof ArcaneCard) && !(cursor.getItem() instanceof ArcaneCard) &&
                !cursor.has(LaserCards.CARGO.get())) return;
        if (data.slot() >= LaserNodeContainer.CARDSLOTS || !(cursor.getItem() instanceof CardCloner)
                || !menu.stillValid(context.player()) || stack.has(LaserCards.CARGO.get())
                || cursor.has(LaserCards.CARGO.get())) {
            ci.cancel();
            context.player().displayClientMessage(Component.translatable("gui.eotp_core.laser.clone_blocked"), true);
        }
    }
}