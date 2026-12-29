package dev.eotp.core.botanical;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import velrondevs.botania.api.mana.ManaPool;
import velrondevs.botania.common.block.block_entity.mana.ManaPoolBlockEntity;
import velrondevs.botania.registry.BotaniaBlocks;

/** Debit once, to the last mana point. All shares are checked before any pool changes. */
public final class AlfheimPower {
    private AlfheimPower() {}
    public static boolean pay(Level level, List<BlockPos> crystals, int required, int cost, List<AlfheimFrame.Swap> changes) {
        if (level == null || level.isClientSide || required < 1 || crystals.size() < required || cost < 0) return false;
        var pools = new ArrayList<ManaPool>(crystals.size());
        var seen = new HashSet<BlockPos>();
        int each = cost / crystals.size(), extra = cost % crystals.size();
        for (var crystal : crystals) {
            if (!seen.add(crystal) || !level.hasChunkAt(crystal) || !level.getBlockState(crystal).is(BotaniaBlocks.naturaPylon)
                    || !(level.getBlockEntity(crystal.below()) instanceof ManaPool pool)
                    || pool.getCurrentMana() < each + (pools.size() < extra ? 1 : 0)) return false;
            pools.add(pool);
        }
        if (!AlfheimFrame.replace(level, changes)) return false;
        for (int i = 0; i < pools.size(); ++i) {
            var pool = pools.get(i);
            int share = each + (i < extra ? 1 : 0);
            if (share > 0) pool.receiveMana(-share);
            if (pool instanceof ManaPoolBlockEntity nativePool) nativePool.craftingEffect(false);
        }
        for (var change : changes) level.updateNeighborsAt(change.pos(), change.from().getBlock());
        return true;
    }
}

