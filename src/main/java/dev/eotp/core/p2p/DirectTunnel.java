package dev.eotp.core.p2p;

import appeng.api.ids.AEComponents;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.parts.IPartItem;
import appeng.me.service.P2PService;
import appeng.parts.p2p.P2PTunnelPart;
import appeng.util.Platform;
import appeng.util.SettingsFrom;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Mechanical and breath contacts are indivisible. A copied/merged second output must never receive them. */
public abstract class DirectTunnel<T extends DirectTunnel<T>> extends P2PTunnelPart<T> implements IGridTickable {
    protected DirectTunnel(IPartItem<?> item) {
        super(item);
        getMainNode().addService(IGridTickable.class, this);
    }

    static boolean live(P2PTunnelPart<?> part) {
        return part.getHost() != null && part.getSide() != null && part.getBlockEntity() != null
                && !part.getBlockEntity().isRemoved() && part.getHost().getPart(part.getSide()) == part
                && part.getMainNode().isOnline() && part.getMainNode().isActive()
                && part.getLevel() instanceof ServerLevel world
                && Platform.areBlockEntitiesTicking(world, part.getBlockEntity().getBlockPos());
    }

    /** Returns null for a valid memory card, otherwise the refusal message. Checked BEFORE AE replaces a part. */
    public static String rejection(P2PTunnelPart<?> target, Item cardType, Short frequency) {
        if (!(cardType instanceof IPartItem<?> item) || !DirectTunnel.class.isAssignableFrom(item.getPartClass()))
            return null;
        var grid = target.getMainNode().getGrid();
        if (frequency == null || frequency == 0 || grid == null) return "message.eotp_core.direct_missing";
        var service = P2PService.get(grid);
        if (!(service.getInput(frequency) instanceof DirectTunnel<?> input)
                || input.getClass() != item.getPartClass() || input.isOutput())
            return "message.eotp_core.direct_missing";
        if (input == target || input.someOtherOutput(target)) return "message.eotp_core.direct_occupied";
        if (!input.compatibleLevel(target)) return "message.eotp_core.kinetic_dimension";
        return null;
    }

    protected boolean compatibleLevel(P2PTunnelPart<?> other) { return true; }

    @SuppressWarnings("unchecked")
    private boolean someOtherOutput(P2PTunnelPart<?> self) {
        return P2PService.get(getMainNode().getGrid()).getOutputs(getFrequency(), (Class<T>)getClass())
                .anyMatch(o -> o != self);
    }

    @Override public void importSettings(SettingsFrom mode, DataComponentMap settings, Player player) {
        // A freshly swapped part can still be waiting for its node. The card handler
        // checked its host before the swap. Let AE retain the pending frequency in that case.
        if (mode == SettingsFrom.MEMORY_CARD && getMainNode().getGrid() != null) {
            String error = rejection(this, getPartItem().asItem(), settings.get(AEComponents.EXPORTED_P2P_FREQUENCY));
            if (error != null) {
                if (player != null) player.displayClientMessage(Component.translatable(error), true);
                return;
            }
        }
        super.importSettings(mode, settings, player);
    }

    final T paired() {
        if (isOutput() || getFrequency() == 0 || !live(this) || getInput() != this) return null;
        var it = getOutputStream().iterator();
        if (!it.hasNext()) return null;
        T other = it.next();
        if (it.hasNext() || other == this || !other.isOutput() || !live(other)
                || other.getInput() != this || other.getFrequency() != getFrequency() || !compatibleLevel(other))
            return null;
        return other;
    }

    final BlockEntity adjacent() {
        if (!(getLevel() instanceof ServerLevel world)) return null;
        var pos = getBlockEntity().getBlockPos().relative(getSide());
        return Platform.areBlockEntitiesTicking(world, pos) ? world.getBlockEntity(pos) : null;
    }
}
