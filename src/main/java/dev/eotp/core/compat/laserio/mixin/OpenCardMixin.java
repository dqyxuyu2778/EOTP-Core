package dev.eotp.core.compat.laserio.mixin;

import com.direwolf20.laserio.common.containers.LaserNodeContainer;
import com.direwolf20.laserio.common.network.data.OpenCardPayload;
import dev.eotp.core.compat.laserio.ArcaneCard;
import dev.eotp.core.compat.laserio.ArcaneCardMenu;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.direwolf20.laserio.common.network.handler.PacketOpenCard", remap = false)
abstract class OpenCardMixin {
    @Inject(method = "lambda$handle$5", at = @At("HEAD"), cancellable = true)
    private void eotp$configuration(IPayloadContext ctx, OpenCardPayload data, CallbackInfo ci) {
        if (!(ctx.player() instanceof ServerPlayer player) ||
                !(player.containerMenu instanceof LaserNodeContainer menu)) return;
        int slot = data.slotNumber();
        if (slot < 0 || slot >= LaserNodeContainer.CARDSLOTS) return;
        var stack = menu.getSlot(slot).getItem();
        if (!(stack.getItem() instanceof ArcaneCard)) return;
        ci.cancel();
        if (!menu.getCarried().isEmpty() || menu.tile == null || !menu.tile.getBlockPos().equals(data.sourcePos())
            || !menu.stillValid(player) || menu.side < 0 || menu.side > 5 ||
            menu.tile.nodeSideCaches[menu.side].itemHandler.getStackInSlot(slot) != stack) return;
        ArcaneCardMenu.open(player, stack, menu.tile, menu.side, slot);
    }
}