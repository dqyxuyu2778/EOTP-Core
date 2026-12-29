package dev.eotp.core.compat.laserio;

import com.direwolf20.laserio.common.blockentities.LaserNodeBE;
import com.direwolf20.laserio.common.items.cards.BaseCard;
import com.direwolf20.laserio.util.BaseCardCache;
import com.direwolf20.laserio.util.ExtractorCardCache;
import com.direwolf20.laserio.util.InserterCardCache;
import dev.eotp.core.compat.aurora.SpecialSource;
import dev.eotp.core.compat.laserio.LaserEndpoints.Family;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Called only inside the native LaserNodeBE.extract loop after its side budget,
 * sleep and redstone checks. No separate tick listener, network or chunk loader. */
public final class LaserTransfer {
    private LaserTransfer() {}

    public static boolean run(ExtractorCardCache from, int[] keyCursors) {
        var node = from.be;
        var stack = from.cardItem;
        if (!(stack.getItem() instanceof ArcaneCard card) || !(node.getLevel() instanceof ServerLevel level)
                || !live(level, from, 1)) return false;
        int upgrades = ArcaneCard.upgrades(stack);
        from.remainingSleep = Math.clamp(BaseCard.getExtractSpeed(stack), CardRule.minimumPeriod(upgrades), 1200);
        var candidates = node.getChannelMatchInserters(from);
        if (candidates.isEmpty()) return false;

        var rule = card.rule(stack);
        var cargo = stack.get(LaserCards.CARGO.get());
        int units = Math.clamp(rule.quantity(), 1, CardRule.max(card.family, upgrades));
        var fromPos = endpoint(from);
        var source = cargo == null ? LaserEndpoints.find(level, fromPos, side(from.direction, from.sneaky), card.family) : null;
        if (source == null && cargo == null) return false;
        List<InserterCardCache> receivers = new ArrayList<>();
        List<CardDispatch.Target> targets = new ArrayList<>();
        for (var to : candidates) {
            if (to.cardItem.getItem() != card || to.channel != from.channel ||
                    !level.dimension().equals(to.relativePos.dimension()) || fromPos.equals(endpoint(to))) continue;
            receivers.add(to);
            targets.add(new CardDispatch.Target(card.family, to.channel, card.rule(to.cardItem), () -> {
                // Reject a stale relative-position cache after block replacement, disconnect or unload.
                if (!live(level, to, 0) || node.getLaserNodeBE(to, BaseCard.CardType.MISSING) != to.be) return null;
                return LaserEndpoints.find(level, endpoint(to), side(to.direction, to.sneaky), card.family);
            }));
        }
        if (targets.isEmpty()) return false;
        int slot = from.direction.ordinal() * 9 + from.cardSlot;
        int cursor = from.roundRobin == 0 ? 0 : node.getRR(from);
        var result = CardDispatch.send(card.family, from.channel, rule, units, from.exact,
            from.roundRobin, cursor, keyCursors[slot], cargo, source, targets);
        if (result == null) return false;
        if (cargo != null || result.remainder() != null) {
            if (result.remainder() == null) stack.remove(LaserCards.CARGO.get());
            else stack.set(LaserCards.CARGO.get(), result.remainder());
            node.setChanged();
        }
        keyCursors[slot] = result.nextKey();
        if (from.roundRobin != 0 && result.delivered() > 0)
            node.roundRobinMap.put(from, (result.target() + 1) % targets.size());

        var to = receivers.get(result.target());
        if (result.delivered() > 0 && node.getShowParticles() && to.be.getShowParticles() && card.family == Family.SOURCE) {
            SpecialSource special = SpecialSource.byId(result.key());
            if (special != null) {
                // Native lasers are local: never draw through walls between distant nodes.
                if (cargo == null) special.showTransfer(level, fromPos, node.getBlockPos());
                special.showTransfer(level, to.be.getBlockPos(), endpoint(to));
            }
        }
        return true;
    }

    private static boolean live(ServerLevel level, BaseCardCache cache, int mode) {
        LaserNodeBE node = cache.be;
        ItemStack card = cache.cardItem;
        if (node.isRemoved() || node.getLevel() != level || !level.isLoaded(node.getBlockPos()) ||
                level.getBlockEntity(node.getBlockPos()) != node || cache.cardSlot < 0 || cache.cardSlot >= 9 ||
                node.nodeSideCaches[cache.direction.ordinal()].itemHandler.getStackInSlot(cache.cardSlot) != card ||
                card.getCount() != 1 || BaseCard.getTransferMode(card) != mode ||
                BaseCard.getChannel(card) != cache.channel || !validDirection(cache.sneaky) ||
                BaseCard.getSneaky(card) != cache.sneaky || !cache.enabled) return false;
        return enabled(node, card);
    }

    public static boolean enabled(LaserNodeBE node, ItemStack card) {
        int mode = BaseCard.getRedstoneMode(card);
        byte channel = BaseCard.getRedstoneChannel(card);
        if (channel < 0 || channel >= 16) return false;
        return mode == 0 || mode == 1 && node.getRedstoneChannelStrength(channel) == 0 ||
            mode == 2 && node.getRedstoneChannelStrength(channel) > 0;
    }

    static boolean validDirection(int override) { return override >= -1 && override < 6; }

    static Direction side(Direction facing, int override) {
        return override == -1 ? facing.getOpposite() : Direction.values()[override];
    }

    private static BlockPos endpoint(BaseCardCache cache) {
        return cache.be.getBlockPos().relative(cache.direction);
    }
}