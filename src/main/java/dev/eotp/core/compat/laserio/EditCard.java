package dev.eotp.core.compat.laserio;

import com.direwolf20.laserio.common.items.cards.BaseCard;
import com.direwolf20.laserio.common.network.data.UpdateCardPayload;
import dev.eotp.core.EOTPCore;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.LinkedHashSet;
import java.util.List;

/** Reuse LaserIO's settings format, adding a menu identity and an ID-only selector. */
record EditCard(int menu, UpdateCardPayload settings, boolean allow, List<ResourceLocation> selected)
        implements CustomPacketPayload {
    static final Type<EditCard> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID,"edit_laser_card"));
    static final StreamCodec<FriendlyByteBuf, EditCard> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, EditCard::menu, UpdateCardPayload.STREAM_CODEC, EditCard::settings,
        ByteBufCodecs.BOOL, EditCard::allow,
        ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list(CardRule.LIMIT)), EditCard::selected,
        EditCard::new);

    @Override public Type<EditCard> type() { return TYPE; }

    static void handle(EditCard edit, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player &&
                player.containerMenu instanceof ArcaneCardMenu open && open.containerId == edit.menu &&
                open.stillValid(player)) edit.apply(open, player);
        });
    }

    static boolean valid(UpdateCardPayload p) {
        return p.mode() >= 0 && p.mode() <= 1 && p.channel() >= 0 && p.channel() < 16
            && p.sneaky() >= -1 && p.sneaky() < 6 && p.redstoneChannel() >= 0 && p.redstoneChannel() < 16
            && p.redstoneMode() >= 0 && p.redstoneMode() <= 2 && p.roundRobin() >= 0 && p.roundRobin() <= 2;
    }

    private void apply(ArcaneCardMenu open, ServerPlayer player) {
        var stack = open.cardItem;
        if (!(stack.getItem() instanceof ArcaneCard card) || !valid(settings)) return;
        var known = LaserEndpoints.types(player.registryAccess(), card.family);
        var keys = new LinkedHashSet<>(selected);
        // Missing IDs may survive a data-pack removal. Never silently broaden a filter
        // by dropping saved IDs on load; the player can explicitly clear them.
        if (keys.size() > CardRule.LIMIT || !keys.stream().allMatch(key ->
            known.contains(key) || card.rule(stack).selection().contains(key))) return;
        int upgrades = ArcaneCard.upgrades(stack);
        int units = Math.clamp(settings.extractAmt(), 1, CardRule.max(card.family, upgrades));
        var next = new CardRule(units, allow, List.copyOf(keys));
        var cargo = stack.get(LaserCards.CARGO.get());
        if (cargo != null && (settings.mode() != 1 || !next.accepts(cargo.key()))) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "gui.eotp_core.laser.pending", cargo.key().toString(), cargo.units()), true);
            return;
        }
        BaseCard.setTransferMode(stack, settings.mode());
        BaseCard.setChannel(stack, settings.channel());
        BaseCard.setSneaky(stack, settings.sneaky());
        BaseCard.setRedstoneChannel(stack, settings.redstoneChannel());
        BaseCard.setRedstoneMode(stack, settings.redstoneMode());
        BaseCard.setExtractSpeed(stack, Math.clamp(settings.ticks(), CardRule.minimumPeriod(upgrades), 1200));
        BaseCard.setPriority(stack, (short)Math.clamp(settings.priority(), -4096, 4096));
        BaseCard.setRoundRobin(stack, settings.roundRobin());
        BaseCard.setExact(stack, settings.exact());
        if (next.equals(CardRule.initial(card.family))) stack.remove(LaserCards.RULE.get());
        else stack.set(LaserCards.RULE.get(), next);
        player.getInventory().setChanged();
    }
}