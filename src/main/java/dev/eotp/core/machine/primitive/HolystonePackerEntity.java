package dev.eotp.core.machine.primitive;

import dev.eotp.core.machine.processing.MachineOutputs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class HolystonePackerEntity extends BlockEntity {
    static final int INPUT = 0, OUTPUT = 1;
    static final int OFF = 0, INSERT = 1, EXTRACT = 2, BOTH = 3;
    static final int AUTO = 1 << 12;
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final int DEFAULT_SIDES = INSERT << (Direction.UP.ordinal() * 2)
            | EXTRACT << (Direction.DOWN.ordinal() * 2) | BOTH << (Direction.NORTH.ordinal() * 2);
    final ItemStackHandler items = new ItemStackHandler(2) {
        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot == INPUT; }
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    private final PackerRecipes recipes = new PackerRecipes();
    private final Port[] ports = new Port[DIRECTIONS.length];
    private final Port unsided = new Port(null);
    private int sides = DEFAULT_SIDES;
    private boolean autoEject;
    private int nextFace;
    private final AdjacentOutputs<IItemHandler> itemOutputs = new AdjacentOutputs<>(Capabilities.ItemHandler.BLOCK);
    private ItemStack failedInput = ItemStack.EMPTY;
    private long retryAt;

    HolystonePackerEntity(BlockPos pos, BlockState state) {
        super(HolystonePacker.ENTITY.get(), pos, state);
        for (Direction dir : DIRECTIONS) ports[dir.ordinal()] = new Port(dir);
    }

    static void tick(Level level, BlockPos pos, BlockState state, HolystonePackerEntity machine) {
        machine.pack(level);
        if (machine.autoEject && level.getGameTime() % 5 == 0) machine.eject(level);
    }

    private void pack(Level level) {
        ItemStack input = items.getStackInSlot(INPUT);
        ItemStack output = items.getStackInSlot(OUTPUT);
        if (input.getCount() < 9 || (!output.isEmpty() && output.getCount() >= output.getMaxStackSize())) return;
        if (level.getGameTime() < retryAt && ItemStack.isSameItemSameComponents(failedInput, input)) return;

        ItemStack result = recipes.result(level, input);
        if (result.isEmpty()) {
            retryLater(input, level);
            return;
        }
        MachineOutputs.pack(items, INPUT, 9, OUTPUT, result);
    }

    private void retryLater(ItemStack input, Level level) {
        failedInput = input.copyWithCount(1);
        retryAt = level.getGameTime() + 20;
    }

    int settings() { return sides | (autoEject ? AUTO : 0); }

    void configure(int button) {
        if (button == AUTO) autoEject = !autoEject;
        else if (button >= 0 && button < DIRECTIONS.length) {
            int shift = button * 2;
            int next = ((sides >> shift) + 1) & BOTH;
            sides = (sides & ~(BOTH << shift)) | (next << shift);
            invalidateCapabilities();
        } else return;
        setChanged();
    }

    private int mode(Direction side) {
        return side == null ? BOTH : sides >> (2 * side.ordinal()) & BOTH;
    }

    IItemHandler port(Direction direction) {
        if (direction == null) return unsided;
        return mode(direction) == OFF ? null : ports[direction.ordinal()];
    }

    private final class Port implements IItemHandler {
        private final Direction side;
        Port(Direction side) { this.side = side; }
        private boolean allowed(int slot) {
            return slot == INPUT ? (mode(side) & INSERT) != 0 : slot == OUTPUT && (mode(side) & EXTRACT) != 0;
        }
        public int getSlots() { return 2; }
        public int getSlotLimit(int slot) { return allowed(slot) ? items.getSlotLimit(slot) : 0; }
        public ItemStack getStackInSlot(int slot) { return allowed(slot) ? items.getStackInSlot(slot) : ItemStack.EMPTY; }
        public boolean isItemValid(int slot, ItemStack stack) { return slot == INPUT && allowed(slot); }
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isItemValid(slot, stack) ? items.insertItem(slot, stack, simulate) : stack;
        }
        public ItemStack extractItem(int slot, int count, boolean simulate) {
            return slot == OUTPUT && allowed(slot) ? items.extractItem(slot, count, simulate) : ItemStack.EMPTY;
        }
    }

    @Override public void setRemoved() {
        itemOutputs.clear();
        super.setRemoved();
    }

    private void eject(Level level) {
        if (items.getStackInSlot(OUTPUT).isEmpty()) return;
        for (int i = 0; i < DIRECTIONS.length; i++) {
            Direction face = DIRECTIONS[(nextFace + i) % DIRECTIONS.length];
            if ((mode(face) & EXTRACT) == 0) continue;
            var target = itemOutputs.get(level, worldPosition, face);
            if (target == null) continue;
            ItemStack stack = items.getStackInSlot(OUTPUT);
            var remainder = ItemHandlerHelper.insertItemStacked(target, stack.copy(), false);
            items.extractItem(OUTPUT, stack.getCount() - remainder.getCount(), false);
            if (items.getStackInSlot(OUTPUT).isEmpty()) break;
        }
        nextFace = (nextFace + 1) % DIRECTIONS.length;
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Sides", sides);
        tag.putBoolean("AutoEject", autoEject);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        sides = tag.contains("Sides") ? tag.getInt("Sides") & (AUTO - 1) : DEFAULT_SIDES;
        autoEject = tag.getBoolean("AutoEject");
    }
}
