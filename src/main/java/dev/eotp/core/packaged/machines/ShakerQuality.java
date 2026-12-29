package dev.eotp.core.packaged.machines;

import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackagePattern;
import java.util.*;

/** Quality is the only ignored component; names, potion data and other components remain exact. */
public final class ShakerQuality {
    private ShakerQuality() {}
    public static boolean applies(IPackagePattern pattern) {
        return pattern != null && pattern.getRecipeInfo() instanceof MachinePackageInfo info && info.kind() == MachineKind.SHAKER;
    }
    public static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(NativeMachineRecipes.withoutQuality(a),NativeMachineRecipes.withoutQuality(b));
    }
    /** Returns an atomic consumption plan, leaving every input untouched until all requirements match. */
    public static int[] plan(List<ItemStack> actual, List<ItemStack> expected, boolean allowExtra) {
        int[] used = new int[actual.size()];
        for (var wanted : expected) {
            int remaining = wanted.getCount();
            for (int i = 0; i < actual.size() && remaining > 0; i++) {
                if (!same(actual.get(i), wanted)) continue;
                int take = Math.min(remaining,actual.get(i).getCount()-used[i]);
                used[i] += take; remaining -= take;
            }
            if (remaining > 0) return null;
        }
        if (!allowExtra) for (int i = 0; i < actual.size(); i++) if (!actual.get(i).isEmpty() && used[i] == 0) return null;
        return used;
    }
}
