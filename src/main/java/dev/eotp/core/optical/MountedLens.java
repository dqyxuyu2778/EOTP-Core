package dev.eotp.core.optical;

import net.minecraft.world.item.ItemStack;

/** The selected optic can depend on the contents of the stack, even for a single item id. */
public interface MountedLens {
    LensCatalog.Lens definition(ItemStack stack);
    static LensCatalog.Lens read(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof MountedLens item ? item.definition(stack) : null;
    }
}
