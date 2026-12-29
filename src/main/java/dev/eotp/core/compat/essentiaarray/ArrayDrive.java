package dev.eotp.core.compat.essentiaarray;

import appeng.api.stacks.KeyCounter;
import appeng.api.storage.IStorageMounts;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.StorageCell;
import java.util.ArrayDeque;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/** The bay owns physical cells. The port mounts their native AE2 inventories. */
public final class ArrayDrive extends ArrayMember<ArrayDrive> {
    private final StorageCell[] inventories;
    private final CellSlots slots;
    // Cells from removed legacy slots are never mounted. A player can reclaim them on opening.
    private final ArrayDeque<ItemStack> pendingReturn = new ArrayDeque<>();

    ArrayDrive(BlockPos pos, BlockState state) {
        super(EssentiaArray.DRIVE.get(), pos, state);
        int size = ((ArrayBlock<?>)state.getBlock()).tier.driveSlots;
        inventories = new StorageCell[size];
        slots = new CellSlots(size);
    }

    private final class CellSlots extends ItemStackHandler {
        CellSlots(int size) { super(size); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return stack.getItem() instanceof RiftCell; }
        @Override public int getSlotLimit(int slot) { return 1; }
        @Override protected void onContentsChanged(int slot) {
            inventories[slot] = null;
            setChanged();
            ArrayPort port = port();
            if (port != null) port.refreshDrives();
        }
        void restore(ItemContainerContents saved) {
            pendingReturn.clear();
            for (int i = 0; i < getSlots(); i++) {
                stacks.set(i, i < saved.getSlots() ? saved.getStackInSlot(i).copy() : ItemStack.EMPTY);
            }
            for (int i = getSlots(); i < saved.getSlots(); i++) {
                var extra = saved.getStackInSlot(i);
                if (extra.isEmpty()) continue;
                int free = stacks.indexOf(ItemStack.EMPTY);
                if (free >= 0) stacks.set(free, extra.copy());
                else pendingReturn.addLast(extra.copy());
            }
            java.util.Arrays.fill(inventories, null);
        }
    }

    void returnLegacyCells(Player player) {
        var inventory = player.getInventory();
        while (!pendingReturn.isEmpty()) {
            int empty = inventory.getFreeSlot();
            if (empty < 0) {
                player.displayClientMessage(Component.translatable("gui.eotp_core.arcane_drive.pending", pendingReturn.size()), false);
                break;
            }
            inventory.setItem(empty, pendingReturn.removeFirst());
            inventory.setChanged();
            setChanged();
        }
    }

    public ItemStackHandler slots() { return slots; }

    private ArrayPort port() {
        if (level == null || level.isClientSide || cluster == null || cluster.isDestroyed() || !level.isLoaded(cluster.port)) return null;
        return level.getBlockEntity(cluster.port) instanceof ArrayPort p && p.getCluster() == cluster ? p : null;
    }
    private StorageCell cell(int slot) {
        ItemStack stack = slots.getStackInSlot(slot);
        if (!(stack.getItem() instanceof RiftCell)) return null;
        if (inventories[slot] == null) {
            inventories[slot] = StorageCells.getCellInventory(stack, () -> {
                StorageCell cell = inventories[slot];
                if (cell != null) cell.persist();
                setChanged();
                ArrayPort p = port();
                if (p != null) p.invalidateVisuals();
            });
        }
        return inventories[slot];
    }
    void mount(IStorageMounts mounts) {
        for (int i = 0; i < slots.getSlots(); i++) {
            var cell = cell(i);
            if (cell != null) mounts.mount(cell);
        }
    }
    void visitCells(java.util.function.Consumer<StorageCell> visitor) {
        for (int slot = 0; slot < inventories.length; slot++) {
            var cell = cell(slot);
            if (cell != null) visitor.accept(cell);
        }
    }
    @Override public void saveAdditional(CompoundTag tag, HolderLookup.Provider regs) {
        super.saveAdditional(tag, regs);
        tag.put("cells", slots.serializeNBT(regs));
        if (!pendingReturn.isEmpty()) {
            tag.put("pendingCells", ItemContainerContents.CODEC.encodeStart(regs.createSerializationContext(
                    net.minecraft.nbt.NbtOps.INSTANCE), ItemContainerContents.fromItems(java.util.List.copyOf(pendingReturn))).getOrThrow());
        }
    }
    @Override public void loadTag(CompoundTag tag, HolderLookup.Provider regs) {
        super.loadTag(tag, regs);
        // NeoForge's deserializer resizes its handler to the saved Size. Read into a
        // temporary handler so a 64-slot legacy tag can never expand a tier-I bay.
        var old = new ItemStackHandler(slots.getSlots());
        if (tag.contains("cells")) old.deserializeNBT(regs, tag.getCompound("cells"));
        var saved = new java.util.ArrayList<ItemStack>();
        for (int i = 0; i < old.getSlots(); i++) saved.add(old.getStackInSlot(i));
        slots.restore(ItemContainerContents.fromItems(saved));
        if (tag.contains("pendingCells")) {
            var pending = ItemContainerContents.CODEC.parse(regs.createSerializationContext(
                    net.minecraft.nbt.NbtOps.INSTANCE), tag.get("pendingCells")).getOrThrow();
            pending.nonEmptyItems().forEach(pendingReturn::addLast);
        }
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder out) {
        super.collectImplicitComponents(out);
        var stacks = new java.util.ArrayList<ItemStack>(slots.getSlots() + pendingReturn.size());
        for (int i = 0; i < slots.getSlots(); i++) stacks.add(slots.getStackInSlot(i));
        stacks.addAll(pendingReturn);
        out.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(stacks));
    }
    @Override protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        var contents = input.get(DataComponents.CONTAINER);
        if (contents != null) slots.restore(contents);
    }
}
