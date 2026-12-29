package dev.eotp.core.compat.aurora;

import com.hollingsworth.arsnouveau.api.imbuement_chamber.IImbuementRecipe;
import com.hollingsworth.arsnouveau.common.block.tile.ImbuementTile;
import com.hollingsworth.arsnouveau.common.crafting.recipes.ImbuementRecipe;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.IdentityHashMap;

public final class SteamImbuement {
    public static final ResourceLocation GRAPHITE = ResourceLocation.fromNamespaceAndPath("kubejs", "imbuement/steam_hop_graphite");
    private static final ResourceLocation HOP = ResourceLocation.fromNamespaceAndPath("immersiveengineering", "ingot_hop_graphite");
    private SteamImbuement() {}

    public static boolean applies(ImbuementTile tile, IImbuementRecipe recipe) {
        // Fast reject: other recipes never run an additional recipe search or scan their surroundings.
        if (!(recipe instanceof ImbuementRecipe standard)
                || !HOP.equals(BuiltInRegistries.ITEM.getKey(standard.output.getItem()))) return false;
        var holder = tile.getRecipeNow();
        return holder != null && GRAPHITE.equals(holder.id());
    }

    private record Draw(BlockPos at, SpecialSourcePort port, int amount) {}
    /**
     * Use Ars' range and search order. SourceUtil itself calls the untyped getSource()
     * and cannot distinguish steam. Preflight the full price before the output tick.
     * Parts of the same large jar must never count more than once.
     */
    public static boolean pay(ServerLevel level, BlockPos origin, int cost) {
        if (cost <= 0) return false;
        var seen = new IdentityHashMap<SpecialSourcePort, Boolean>();
        var plan = new ArrayList<Draw>();
        int remaining = cost;
        for (BlockPos pos : BlockPos.withinManhattan(origin, 2, 2, 2)) {
            if (pos.equals(origin) || !level.isLoaded(pos)) continue;
            var state = level.getBlockState(pos);
            if (!state.hasBlockEntity()) continue;
            var tile = level.getBlockEntity(pos);
            if (tile == null) continue;
            var storage = level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, state, tile, null);
            if (!(storage instanceof SpecialSourcePort port) || seen.put(port, Boolean.TRUE) != null) continue;
            // Ordinary Ars jars and the formed large jar have stable local storage. An ME
            // connection may share its backing network with other proxies so never add them.
            int request = storage instanceof AuroraTank ? remaining : cost;
            int available = port.extract(SpecialSource.STEAM, request, true);
            if (available <= 0) continue;
            if (!(storage instanceof AuroraTank)) {
                if (available != cost) continue;
                plan.clear();
                remaining = cost;
            }
            plan.add(new Draw(pos.immutable(), port, available));
            remaining -= available;
            if (remaining == 0) break;
        }
        if (remaining != 0) return false;
        for (int i = 0; i < plan.size(); i++) {
            Draw draw = plan.get(i);
            int got = draw.port.extract(SpecialSource.STEAM, draw.amount, false);
            if (got != draw.amount) {
                if (got > 0) draw.port.receive(SpecialSource.STEAM, got, false);
                for (int j = 0; j < i; j++) {
                    var previous = plan.get(j);
                    previous.port.receive(SpecialSource.STEAM, previous.amount, false);
                }
                return false;
            }
        }
        for (var draw : plan) SpecialSource.STEAM.showTransfer(level, draw.at, origin);
        return true;
    }
}
