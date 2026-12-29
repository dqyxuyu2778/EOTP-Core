package dev.eotp.core.integration.revelation;

import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * One result per completed item ritual. The regular output still lives in the
 * KubeJS offering slot so existing hoppers see it. A full centre (e.g. creative
 * input) keeps only the actual insertion remainder in the existing job tag.
 * Never materialise an output from the recipe or a client preview.
 */
final class RitualOutput implements IItemHandlerModifiable {
    private static final String REMAINDER = "unclaimed_item";
    private final Supplier<CompoundTag> completed;
    private final Supplier<IItemHandler> center;
    private final HolderLookup.Provider registries;
    private final Runnable taken;

    RitualOutput(Supplier<CompoundTag> completed, Supplier<IItemHandler> center,
                 HolderLookup.Provider registries, Runnable taken) {
        this.completed = completed;
        this.center = center;
        this.registries = registries;
        this.taken = taken;
    }

    static void store(CompoundTag job, IItemHandler center, ItemStack product, HolderLookup.Provider registries) {
        if (product.isEmpty() || product.getCount() != 1 || !"item".equals(job.getString("action"))) {
            throw new IllegalArgumentException("Expected one ritual item");
        }
        ItemStack rest = center.insertItem(0, product, false);
        if (rest.isEmpty()) job.putBoolean("in_slot", true);
        else job.put(REMAINDER, rest.save(registries));
    }

    static boolean buffered(CompoundTag job) {
        return job != null && job.contains(REMAINDER, Tag.TAG_COMPOUND);
    }

    static boolean inCenter(CompoundTag job, IItemHandler center) {
        if (job == null || !job.getBoolean("in_slot") || center == null || center.getSlots() != 1
                || !"item".equals(job.getString("action"))) return false;
        var stack = center.getStackInSlot(0);
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(job.getString("result"));
    }

    static ItemStack takeRemainder(CompoundTag job, HolderLookup.Provider registries, boolean simulate) {
        if (!buffered(job)) return ItemStack.EMPTY;
        ItemStack stack = ItemStack.parseOptional(registries, job.getCompound(REMAINDER));
        if (!simulate) job.remove(REMAINDER);
        return stack;
    }

    @Override public int getSlots() { return 1; }
    @Override public int getSlotLimit(int slot) { return 1; }
    @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }

    @Override public ItemStack getStackInSlot(int slot) {
        if (slot != 0) return ItemStack.EMPTY;
        var job = completed.get();
        if (job == null || !"item".equals(job.getString("action"))) return ItemStack.EMPTY;
        if (buffered(job)) return takeRemainder(job, registries, true);
        var inv = center.get();
        // LDLib2 mutates the source of a quick move before it writes the remainder back.
        return inCenter(job, inv) ? inv.getStackInSlot(0).copyWithCount(1) : ItemStack.EMPTY;
    }

    @Override public void setStackInSlot(int slot, ItemStack remaining) {
        // A quick move that did not fit writes nothing. Never accept a client-supplied item.
        if (remaining.isEmpty()) extractItem(slot, 1, false);
    }

    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot != 0 || amount <= 0) return ItemStack.EMPTY;
        var job = completed.get();
        if (job == null || !"item".equals(job.getString("action"))) return ItemStack.EMPTY;
        ItemStack result;
        if (buffered(job)) result = takeRemainder(job, registries, simulate);
        else {
            var inv = center.get();
            if (!inCenter(job, inv)) return ItemStack.EMPTY;
            result = inv.extractItem(0, 1, simulate);
        }
        if (!simulate && !result.isEmpty()) {
            job.remove("in_slot");
            taken.run();
        }
        return result;
    }
}
