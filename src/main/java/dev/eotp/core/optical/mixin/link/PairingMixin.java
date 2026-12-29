package dev.eotp.core.optical.mixin.link;

import appeng.api.ids.AEComponents;
import appeng.api.implementations.items.IMemoryCard;
import appeng.parts.p2p.P2PTunnelPart;
import appeng.util.InteractionUtil;
import dev.eotp.core.optical.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=P2PTunnelPart.class,remap=false)
public abstract class PairingMixin {
    // A memory card normally replaces a different part BEFORE importing the frequency.
    // Guard it before that conversion so a rejected second endpoint keeps its original part.
    @Inject(method="onUseItemOn",at=@At("HEAD"),cancellable=true)
    private void eotp$singleOutput(ItemStack held, Player player, InteractionHand hand, Vec3 hit,
            CallbackInfoReturnable<Boolean> cir) {
        if (!(held.getItem() instanceof IMemoryCard) || player.level().isClientSide || hand!=InteractionHand.MAIN_HAND
                || InteractionUtil.isInAlternateUseMode(player)
                || held.get(AEComponents.EXPORTED_P2P_TYPE) != OpticalContent.TUNNEL.get()) return;
        Short freq = held.get(AEComponents.EXPORTED_P2P_FREQUENCY);
        if (freq == null) return;
        var target = (P2PTunnelPart<?>)(Object)this;
        boolean sameGrid=BeamTunnel.canBindHere(target,freq);
        if (!sameGrid || BeamTunnel.occupied(target,freq)) {
            player.displayClientMessage(Component.translatable(sameGrid
                    ? "message.eotp_core.beam_paired" : "message.eotp_core.beam_grid"),true);
            cir.setReturnValue(true);
        }
    }
}
