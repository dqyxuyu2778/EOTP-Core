package dev.eotp.core.compat.reconstruction;

import appeng.api.inventories.ItemTransfer;
import appeng.util.inv.AppEngInternalInventory;
import de.ellpeck.actuallyadditions.api.internal.IAtomicReconstructor;
import de.ellpeck.actuallyadditions.mod.crafting.LaserRecipe;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * One physical inventory. The two large stacks never enter a cursor, a menu packet,
 * a drop or a vanilla ItemStack codec. Automation gets a directional view only.
 */
final class ChamberContents implements IItemHandler {
    static final int INPUT = 0, OUTPUT = 1, CAPACITY = 512;
    private static final String[] KEYS = {"Input", "Output"};
    private final AppEngInternalInventory stocks = new AppEngInternalInventory(null, 2, CAPACITY);
    private final Runnable changed;
    private boolean transferring;

    ChamberContents(Runnable changed) { this.changed = changed; }

    @Override public int getSlots() { return 2; }
    @Override public int getSlotLimit(int slot) { return CAPACITY; }
    @Override public ItemStack getStackInSlot(int slot) { return stocks.getStackInSlot(slot).copy(); }
    int count(int slot) { return stocks.getStackInSlot(slot).getCount(); }
    int signal() { return count(INPUT) == 0 ? 0 : 1 + 14 * count(INPUT) / CAPACITY; }

    /** A menu, world renderer or player can only hold a legal native stack. */
    ItemStack portion(int slot) {
        ItemStack stock = stocks.getStackInSlot(slot);
        return stock.copyWithCount(Math.min(stock.getCount(), stock.getMaxStackSize()));
    }

    ItemStack display() {
        return stocks.getStackInSlot(count(INPUT) == 0 ? OUTPUT : INPUT).copyWithCount(1);
    }

    @Override public boolean isItemValid(int slot, ItemStack candidate) {
        return slot == INPUT && !candidate.isEmpty() && LaserRecipe.getRecipeForStack(candidate)
                .filter(holder -> holder.value().getEnergy() > 0).isPresent();
    }

    private int room(int slot, ItemStack stack) {
        var current = stocks.getStackInSlot(slot);
        return current.isEmpty() || ItemStack.isSameItemSameComponents(current, stack)
                ? CAPACITY - current.getCount() : 0;
    }

    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (transferring || !isItemValid(slot, stack)) return stack;
        int accepted = Math.min(stack.getCount(), room(INPUT, stack));
        if (accepted <= 0) return stack;
        if (!simulate) {
            stocks.setItemDirect(INPUT, stack.copyWithCount(count(INPUT) + accepted));
            changed.run();
        }
        return stack.copyWithCount(stack.getCount() - accepted);
    }

    @Override public ItemStack extractItem(int slot, int requested, boolean simulate) {
        return slot == OUTPUT ? withdraw(OUTPUT, requested, simulate) : ItemStack.EMPTY;
    }

    /** Left click moves one normal stack, right click deposits one or takes half. */
    ItemStack pickup(int slot, ItemStack cursor, boolean right) {
        if (cursor.isEmpty()) {
            int shown = portion(slot).getCount();
            return withdraw(slot, right ? (shown + 1) / 2 : shown, false);
        }
        if (slot == INPUT) {
            var offered = right ? cursor.copyWithCount(1) : cursor;
            int moved = offered.getCount() - insertItem(INPUT, offered, false).getCount();
            return cursor.copyWithCount(cursor.getCount() - moved);
        }
        if (!ItemStack.isSameItemSameComponents(cursor, stocks.getStackInSlot(OUTPUT))) return cursor;
        int space = cursor.getMaxStackSize() - cursor.getCount();
        int taken = withdraw(OUTPUT, space, false).getCount();
        return cursor.copyWithCount(cursor.getCount() + taken);
    }

    /** Manual access can recover the input even after the recipe was removed by a reload. */
    ItemStack withdraw(int slot, int requested, boolean simulate) {
        if (transferring || requested <= 0) return ItemStack.EMPTY;
        var stored = stocks.getStackInSlot(slot);
        int taken = Math.min(requested, Math.min(stored.getCount(), stored.getMaxStackSize()));
        if (taken <= 0) return ItemStack.EMPTY;
        var stack = stored.copyWithCount(taken);
        if (!simulate) {
            stocks.setItemDirect(slot, stored.copyWithCount(stored.getCount() - taken));
            changed.run();
        }
        return stack;
    }

    /**
     * The emitter already paid AA's firing cost. Match again on every hit with
     * the same first-match lookup as the default lens (including data reloads).
     */
    ItemStack convert(IAtomicReconstructor emitter, HolderLookup.Provider registries) {
        if (transferring || count(INPUT) == 0 || count(OUTPUT) == CAPACITY) return ItemStack.EMPTY;
        var source = stocks.getStackInSlot(INPUT);
        var holder = LaserRecipe.getRecipeForStack(source);
        if (holder.isEmpty()) return ItemStack.EMPTY;
        var recipe = holder.get().value();
        var result = recipe.getResultItem(registries);
        int price = recipe.getEnergy();
        // AA 1.3.26 uses STRICT_SINGLE_ITEM_CODEC. Never guess a malformed recipe's yield.
        if (price <= 0 || result.isEmpty() || result.getCount() != 1) return ItemStack.EMPTY;
        int made = Math.min(Math.min(source.getCount(), room(OUTPUT, result)), emitter.getEnergy() / price);
        if (made <= 0) return ItemStack.EMPTY;
        transferring = true;
        try {
            // Bound by energy / price, so the product fits in an int.
            emitter.extractEnergy(made * price);
            stocks.setItemDirect(INPUT, source.copyWithCount(source.getCount() - made));
            stocks.setItemDirect(OUTPUT, result.copyWithCount(count(OUTPUT) + made));
        } finally {
            transferring = false;
        }
        changed.run();
        return result.copyWithCount(1);
    }

    /** Drain at most one chamber, even for pathological handlers that accept one at a time. */
    int eject(ItemTransfer destination) {
        if (transferring || destination == null || count(OUTPUT) == 0) return 0;
        int before = count(OUTPUT);
        transferring = true;
        try {
            while (count(OUTPUT) != 0) {
                ItemStack offered = portion(OUTPUT);
                int offeredCount = offered.getCount();
                ItemStack leftover = destination.addItems(offered, false);
                int sent = offeredCount - leftover.getCount();
                if (sent <= 0) break;
                var stock = stocks.getStackInSlot(OUTPUT);
                stocks.setItemDirect(OUTPUT, stock.copyWithCount(stock.getCount() - sent));
                if (!leftover.isEmpty()) break;
            }
        } finally {
            transferring = false;
            if (before != count(OUTPUT)) changed.run();
        }
        return before - count(OUTPUT);
    }

    void save(CompoundTag tag, HolderLookup.Provider registries) {
        for (int slot = 0; slot < getSlots(); slot++) {
            var stock = stocks.getStackInSlot(slot);
            if (stock.isEmpty()) {
                tag.remove(KEYS[slot]);
                continue;
            }
            var entry = new CompoundTag();
            entry.put("Item", stock.copyWithCount(1).save(registries));
            entry.putInt("Amount", stock.getCount());
            tag.put(KEYS[slot], entry);
        }
    }

    void load(CompoundTag tag, HolderLookup.Provider registries) {
        for (int slot = 0; slot < getSlots(); slot++) {
            var entry = tag.getCompound(KEYS[slot]);
            var item = ItemStack.parseOptional(registries, entry.getCompound("Item"));
            int amount = Math.clamp(entry.getInt("Amount"), 0, CAPACITY);
            stocks.setItemDirect(slot, item.isEmpty() || amount == 0 ? ItemStack.EMPTY : item.copyWithCount(amount));
        }
    }

    void addDrops(List<ItemStack> drops) {
        for (int slot = 0; slot < getSlots(); slot++) {
            var stock = stocks.getStackInSlot(slot);
            if (stock.isEmpty()) continue;
            int limit = stock.getMaxStackSize();
            for (int remaining = stock.getCount(); remaining > 0; remaining -= limit) {
                drops.add(stock.copyWithCount(Math.min(remaining, limit)));
            }
        }
    }

    void clear() {
        stocks.clear();
        changed.run();
    }
}
