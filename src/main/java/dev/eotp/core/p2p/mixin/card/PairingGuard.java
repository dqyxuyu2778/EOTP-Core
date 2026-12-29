package dev.eotp.core.p2p.mixin.card;

import appeng.api.ids.AEComponents;
import appeng.api.implementations.items.IMemoryCard;
import appeng.parts.p2p.P2PTunnelPart;
import appeng.util.InteractionUtil;
import dev.eotp.core.p2p.DirectTunnel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = P2PTunnelPart.class, remap = false)
abstract class PairingGuard {
    @Inject(method = "onUseItemOn", at = @At("HEAD"), cancellable = true)
    private void eotp$checkCard(ItemStack held, Player player, InteractionHand hand, Vec3 hit,
                                CallbackInfoReturnable<Boolean> cir) {
        if (hand != InteractionHand.MAIN_HAND || !(held.getItem() instanceof IMemoryCard)
                || player.level().isClientSide || InteractionUtil.isInAlternateUseMode(player)) return;
        String error = DirectTunnel.rejection((P2PTunnelPart<?>)(Object)this,
                held.get(AEComponents.EXPORTED_P2P_TYPE), held.get(AEComponents.EXPORTED_P2P_FREQUENCY));
        if (error != null) {
            player.displayClientMessage(Component.translatable(error), true);
            cir.setReturnValue(true);
        }
    }
}
