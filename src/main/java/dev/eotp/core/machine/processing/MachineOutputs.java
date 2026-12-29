package dev.eotp.core.machine.processing;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Complete batches only. The owning machine is the sole writer to its internal output. */
public final class MachineOutputs {
    private MachineOutputs() {}

    public static boolean fits(ItemStackHandler slots, int slot, ItemStack result) {
        var current = slots.getStackInSlot(slot);
        return !result.isEmpty()
                && (current.isEmpty() || ItemStack.isSameItemSameComponents(current, result))
                && result.getCount() <= Math.min(slots.getSlotLimit(slot), result.getMaxStackSize()) - current.getCount();
    }

    /** Internal insertion bypasses the exposed output-only capability's insertion filter. */
    public static void put(ItemStackHandler slots, int slot, ItemStack result) {
        slots.setStackInSlot(slot, result.copyWithCount(slots.getStackInSlot(slot).getCount() + result.getCount()));
    }

    public static boolean fits(IFluidHandler tank, FluidStack result) {
        return !result.isEmpty() && tank.fill(result, IFluidHandler.FluidAction.SIMULATE) == result.getAmount();
    }

    /** Zero-duration internal crafting, after RecipeManager has rejected recipes with remainders. */
    public static boolean pack(ItemStackHandler slots, int from, int cost, int to, ItemStack result) {
        if (cost <= 0 || from == to || !fits(slots, to, result)
                || slots.extractItem(from, cost, true).getCount() != cost) return false;
        slots.extractItem(from, cost, false);
        put(slots, to, result);
        return true;
    }
}
