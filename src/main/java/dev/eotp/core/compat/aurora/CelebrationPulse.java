package dev.eotp.core.compat.aurora;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import velrondevs.botania.api.internal.ManaBurst;
import velrondevs.botania.api.mana.BasicLensItem;

/** One whole batch per real hit, even when the celebratory effect is the second lens. */
public final class CelebrationPulse {
    public static final int YIELD = 50;

    static boolean hasRoom(SpecialSourcePort tank) {
        return tank.receive(SpecialSource.CELEBRATION, YIELD, true) == YIELD;
    }

    static ItemStack accept(ManaBurst burst, BlockPos pos, SpecialSourcePort tank, Item celebratory) {
        if (burst.isFake() || burst.getMana() <= 0 || burst.hasAlreadyCollidedAt(pos) || !hasRoom(tank)) {
            return ItemStack.EMPTY;
        }
        ItemStack lens = burst.getSourceLens();
        if (!lens.is(celebratory) && lens.getItem() instanceof BasicLensItem primary) {
            lens = primary.getCompositeLens(lens);
        }
        if (!lens.is(celebratory)) return ItemStack.EMPTY;
        if (tank.receive(SpecialSource.CELEBRATION, YIELD, false) != YIELD) return ItemStack.EMPTY;
        // Native setCollidedAt is idempotent and persisted with the projectile.
        burst.setCollidedAt(pos);
        return lens;
    }

    private CelebrationPulse() {}
}
