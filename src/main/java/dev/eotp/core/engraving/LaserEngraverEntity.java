package dev.eotp.core.engraving;

import dev.eotp.core.machine.processing.WorkCycle;
import appeng.api.config.Actionable;
import appeng.api.config.Settings;
import appeng.api.config.InscriberInputCapacity;
import appeng.api.config.YesNo;
import appeng.api.util.IConfigManager;
import appeng.api.util.IConfigurableObject;
import appeng.api.config.PowerMultiplier;
import appeng.api.implementations.blockentities.ICrankable;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.orientation.BlockOrientation;
import appeng.api.stacks.AEItemKey;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.IUpgradeableObject;
import appeng.api.upgrades.UpgradeInventories;
import appeng.blockentity.grid.AENetworkedPoweredBlockEntity;
import appeng.core.definitions.AEItems;
import appeng.core.settings.TickRates;
import appeng.me.helpers.MachineSource;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemStackHandler;
import appeng.api.inventories.InternalInventory;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.filter.IAEItemFilter;

/** Each head owns its mask, stock, jam latch, paid work and result. One AE node and upgrade tray per casing. */
public final class LaserEngraverEntity extends AENetworkedPoweredBlockEntity implements IGridTickable, IUpgradeableObject, IConfigurableObject {
    static final int BOARD = 0, SILICON = 1, MASK = 2, OUTPUT = 3;
    final int lanes;
    final IItemHandlerModifiable items;
    private final AppEngInternalInventory inventory;
    private final IUpgradeInventory upgrades;
    private final IItemHandler port = new Automation(-1);
    private final IItemHandler boardPort = new Automation(BOARD);
    private final IItemHandler siliconPort = new Automation(SILICON);
    private final IItemHandler outputPort = new Automation(OUTPUT);
    private final IConfigManager config = IConfigManager.builder((manager,setting) -> {
        if (setting==Settings.INSCRIBER_INPUT_CAPACITY) {
            limitInputs(manager.getSetting(Settings.INSCRIBER_INPUT_CAPACITY));
        }
        if (setting==Settings.INSCRIBER_SEPARATE_SIDES && getLevel()!=null) invalidateCapabilities();
        changed();
    }).registerSetting(Settings.INSCRIBER_SEPARATE_SIDES,YesNo.NO)
      .registerSetting(Settings.AUTO_EXPORT,YesNo.YES)
      .registerSetting(Settings.INSCRIBER_INPUT_CAPACITY,InscriberInputCapacity.SIXTY_FOUR).build();

    @Override public IConfigManager getConfigManager() { return config; }
    private void limitInputs(InscriberInputCapacity limit) {
        // Only clamp future insertions. Existing stacks remain fully recoverable.
        for (int n=0;n<lanes;++n) {
            inventory.setMaxStackSize(4*n+BOARD,limit.capacity);
            inventory.setMaxStackSize(4*n+SILICON,limit.capacity);
        }
    }
    private final MachineSource source = new MachineSource(this);
    private final WorkCycle[] work;
    private final int[] motion;
    private final Fault[] faults;
    private final ItemStack[] visible;
    ItemStack displayStack(int slot) {
        return level != null && level.isClientSide ? visible[slot] : items.getStackInSlot(slot);
    }
    private boolean loading, syncing, redrawn, exporting;
    private int first, dirty = -1;
    private long clientSyncTick;

    private record Fault(Item board, Item silicon, Item mask) {}

    LaserEngraverEntity(BlockPos pos, BlockState state) {
        super(state.is(Circuits.EXTENDED.get()) ? Circuits.EXTENDED_ENTITY.get() : Circuits.LASER_ENTITY.get(), pos, state);
        lanes = state.is(Circuits.EXTENDED.get()) ? 4 : 1;
        visible = new ItemStack[4 * lanes];
        java.util.Arrays.fill(visible, ItemStack.EMPTY);
        work = new WorkCycle[lanes];
        java.util.Arrays.setAll(work, lane -> new WorkCycle());
        motion = new int[lanes];
        faults = new Fault[lanes];
        getMainNode().setIdlePowerUsage(0).addService(IGridTickable.class, this);
        setInternalMaxPower(1600D * lanes);
        setPowerSides(getGridConnectableSides(getOrientation()));
        upgrades = UpgradeInventories.forMachine(state.getBlock().asItem(), 4, this::changed);
        inventory = new AppEngInternalInventory(this, lanes * 4, 64, new IAEItemFilter() {
            @Override public boolean allowInsert(InternalInventory inv, int slot, ItemStack stack) {
                if (locked(slot / 4)) return false;
                return switch (slot % 4) {
                    case BOARD -> Circuits.isBoard(stack);
                    case SILICON -> Circuits.isSilicon(stack);
                    case MASK -> PhotomaskItem.design(stack) != null;
                    default -> false;
                };
            }
            @Override public boolean allowExtract(InternalInventory inv, int slot, int amount) {
                return slot % 4 == OUTPUT ? !exporting : !locked(slot / 4);
            }
        });
        for (int i=0; i<lanes; i++) inventory.setMaxStackSize(i*4+MASK, 1);
        items = (IItemHandlerModifiable)inventory.toItemHandler();
    }
    @Override public InternalInventory getInternalInventory() { return inventory; }
    @Override public IItemHandler getExposedItemHandler(Direction side) { return automation(side); }
    @Override public void onChangeInventory(AppEngInternalInventory inv, int slot) {
        if (loading || level == null || level.isClientSide) return;
        dirty |= 1 << (slot / 4);
        if (slot % 4 == BOARD || slot % 4 == MASK) redrawn = true;
    }
    @Override public void saveChangedInventory(AppEngInternalInventory inv) { changed(); }
    @Override public Direction getFront() {
        return getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
    }
    @Override public Set<Direction> getGridConnectableSides(BlockOrientation orientation) {
        return EnumSet.complementOf(EnumSet.of(getFront()));
    }
    @Override protected void onOrientationChanged(BlockOrientation orientation) {
        super.onOrientationChanged(orientation);
        setPowerSides(getGridConnectableSides(orientation));
    }
    ICrankable crankable(Direction side) { return side == getFront() ? null : new Crankable(); }
    @Override public IUpgradeInventory getUpgrades() { return upgrades; }
    IItemHandler automation(Direction side) {
        if(side==null || config.getSetting(Settings.INSCRIBER_SEPARATE_SIDES)==YesNo.NO)return port;
        return side==Direction.UP?boardPort:side==Direction.DOWN?siliconPort:outputPort;
    }

    private void changed() {
        if (loading || level == null || level.isClientSide) return;
        saveChanges();
        if (!syncing) getMainNode().ifPresent((grid, node) -> grid.getTickManager().alertDevice(node));
    }
    boolean locked(int lane) { return work[lane].ticks() > 0; }
    boolean active(int lane) { return motion[lane] > 0; }
    private ItemStack at(int lane, int index) { return items.getStackInSlot(lane * 4 + index); }
    CircuitPattern design(int lane) { return PhotomaskItem.design(displayStack(lane * 4 + MASK)); }
    int status(int lane) { return faults[lane] != null ? -1 : work[lane].ticks(); }
    int beamColor(int lane) { var p = design(lane); return p == null ? 0 : p.color(); }
    float fraction(int lane, float partialTick) {
        if (!active(lane) || level == null) return 0F;
        double dt = Math.clamp(level.getGameTime() - clientSyncTick + (double)partialTick, 0D, 10D);
        return (float)Math.clamp((work[lane].ticks() + motion[lane] * dt) / LaserCycle.STEPS, 0D, 1D);
    }
    private Fault currentInputs(int lane) {
        return new Fault(at(lane, BOARD).getItem(), at(lane, SILICON).getItem(), at(lane, MASK).getItem());
    }
    private LaserCycle.Job job(int i) {
        var mask = design(i);
        var board = at(i, BOARD);
        var silicon = at(i, SILICON);
        var out = at(i, OUTPUT);
        if (mask == null || board.isEmpty() || silicon.isEmpty() || !Circuits.isBoard(board) || !Circuits.isSilicon(silicon)
                || Circuits.item(mask.result()) == Items.AIR || Circuits.item(mask.board()) == Items.AIR
                || Circuits.item(mask.silicon()) == Items.AIR) return LaserCycle.Job.WAIT;
        boolean fits = !out.isEmpty() && out.getCount() < Math.min(out.getMaxStackSize(), items.getSlotLimit(i*4+OUTPUT))
                && ItemStack.isSameItemSameComponents(out, new ItemStack(Circuits.item(mask.result())));
        return LaserCycle.decide(mask, Circuits.itemId(board).toString(), Circuits.itemId(silicon).toString(),
                out.isEmpty(), fits, faults[i] != null);
    }

    @Override public TickingRequest getTickingRequest(IGridNode node) {
        return new TickingRequest(TickRates.Inscriber, false);
    }
    /** A grid tick service also exists for a stand-alone node. The local FE/crank buffer is checked first. */
    private boolean pay(IGrid grid, int steps) {
        double cost = steps * 10D;
        if (extractAEPower(cost, Actionable.SIMULATE, PowerMultiplier.CONFIG) >= cost - 1e-6)
            return extractAEPower(cost, Actionable.MODULATE, PowerMultiplier.CONFIG) >= cost - 1e-6;
        var power = grid.getEnergyService();
        return power.extractAEPower(cost, Actionable.SIMULATE, PowerMultiplier.CONFIG) >= cost - 1e-6
                && power.extractAEPower(cost, Actionable.MODULATE, PowerMultiplier.CONFIG) >= cost - 1e-6;
    }
    /** Network may accept zero or a partial stack. Keep the unaccepted suffix in the same real output slot. */
    private boolean offer(int lane, IGridNode node) {
        var stack = at(lane, OUTPUT);
        if (stack.isEmpty() || config.getSetting(Settings.AUTO_EXPORT)==YesNo.NO) return false;
        if (!node.isActive() || exporting) return true;
        exporting = true;
        try {
            int count = stack.getCount();
            long accepted = node.getGrid().getStorageService().getInventory().insert(AEItemKey.of(stack),
                    count, Actionable.MODULATE, source);
            int left = LaserCycle.remaining(count, accepted);
            if (left < count) items.setStackInSlot(lane * 4 + OUTPUT, left == 0 ? ItemStack.EMPTY : stack.copyWithCount(left));
            return left != 0;
        } finally { exporting = false; }
    }
    private void commit(int lane, LaserCycle.Job order) {
        int base = 4 * lane;
        work[lane].clear();
        items.extractItem(base + BOARD, 1, false);
        items.extractItem(base + SILICON, 1, false);
        faults[lane] = order == LaserCycle.Job.MISMATCH ? currentInputs(lane) : null;
        if (faults[lane] == null) {
            var out = at(lane, OUTPUT);
            items.setStackInSlot(base + OUTPUT, out.isEmpty() ? new ItemStack(Circuits.item(design(lane).result()))
                    : out.copyWithCount(out.getCount() + 1));
        }
        redrawn = true;
    }
    @Override public TickRateModulation tickingRequest(IGridNode node, int elapsed) {
        if (level == null || level.isClientSide || isRemoved()) return TickRateModulation.SLEEP;
        int speed = LaserCycle.speed(upgrades.getInstalledUpgrades(AEItems.SPEED_CARD));
        boolean processing = false, pending = false, success = false, fail = false;
        syncing = true;
        try {
            // Rotating order avoids starving later heads with a small crank or limited external feed.
            for (int offset = 0; offset < lanes; offset++) {
                int i = (first + offset) % lanes;
                int flag = 1 << i;
                boolean inputChanged = (dirty & flag) != 0;
                if (inputChanged) {
                    dirty &= ~flag;
                    if (faults[i] != null && !faults[i].equals(currentInputs(i))) faults[i] = null;
                }
                if (!at(i, OUTPUT).isEmpty() && (!locked(i) || elapsed > 1 || level.getGameTime() % 10 == 0))
                    pending |= offer(i, node);
                else if (!at(i, OUTPUT).isEmpty()) pending = true;
                int paid = 0;
                var order = locked(i) && !inputChanged ? LaserCycle.Job.PROCESS : job(i);
                if (order == LaserCycle.Job.WAIT && locked(i)) { work[i].clear(); redrawn = true; }
                if (order != LaserCycle.Job.WAIT) {
                    int steps = work[i].quote(LaserCycle.STEPS, speed);
                    if (pay(node.getGrid(), steps)) {
                        paid = speed;
                        processing = true;
                        if (work[i].advance(LaserCycle.STEPS, steps)) {
                            paid = 0;
                            order = job(i);
                            if (order == LaserCycle.Job.WAIT) { work[i].clear(); redrawn = true; }
                            else {
                                commit(i, order);
                                if (order == LaserCycle.Job.PROCESS) { success = true; pending |= offer(i, node); }
                                else fail = true;
                            }
                        }
                    } else pending = true;
                }
                if (motion[i] != paid) redrawn = true;
                motion[i] = paid;
            }
        } finally {
            syncing = false;
            first = (first + 1) % lanes;
        }
        if (processing) level.blockEntityChanged(worldPosition);
        if (success || fail) level.playSound(null, worldPosition, fail ? SoundEvents.ITEM_BREAK : SoundEvents.SMITHING_TABLE_USE,
                SoundSource.BLOCKS, .45F, fail ? .9F : 1.6F);
        if (redrawn || (processing && level.getGameTime() % 10 == 0)) {
            markForUpdate();
            redrawn = false;
        }
        if (processing) return TickRateModulation.URGENT;
        return pending ? TickRateModulation.SLOWER : TickRateModulation.SLEEP;
    }

    @Override public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        upgrades.writeToNBT(tag, "upgrades", registries);
        config.writeToNBT(tag, registries);
        int[] paidSteps = new int[lanes];
        for (int i = 0; i < lanes; i++) paidSteps[i] = work[i].ticks();
        tag.putIntArray("PaidSteps", paidSteps);
        int jammed = 0;
        for (int i = 0; i < lanes; ++i)
            if (faults[i] != null && faults[i].equals(currentInputs(i))) jammed |= 1 << i;
        tag.putInt("Jammed", jammed);
    }
    @Override public void loadTag(CompoundTag tag, HolderLookup.Provider registries) {
        loading = true;
        try {
            super.loadTag(tag, registries);
            if (!tag.contains("inv") && tag.contains("Inventory")) {
                var old = tag.getCompound("Inventory");
                old.putInt("Size", 4);
                var legacy = new ItemStackHandler(4);
                legacy.deserializeNBT(registries, old);
                for (int i=0; i<4; i++) inventory.setItemDirect(i, legacy.getStackInSlot(i));
            }
            upgrades.readFromNBT(tag, "upgrades", registries);
            config.readFromNBT(tag, registries);
            limitInputs(config.getSetting(Settings.INSCRIBER_INPUT_CAPACITY));
            var saved = tag.getIntArray("PaidSteps");
            int jammed = tag.contains("Jammed") ? tag.getInt("Jammed") : tag.getBoolean("Fault") ? 1 : 0;
            for (int i = 0; i < lanes; ++i) {
                faults[i] = (jammed & (1 << i)) != 0 ? currentInputs(i) : null;
                int steps = i < saved.length ? saved[i] : i == 0 ? LaserCycle.fromLegacy(tag.getInt("Progress")) : 0;
                work[i].restore(job(i) == LaserCycle.Job.WAIT ? 0 : Math.clamp(steps, 0, LaserCycle.STEPS - 1));
                motion[i] = 0;
            }
            dirty = -1;
        } finally { loading = false; }
    }
    @Override protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        for (int i = 0; i < lanes; ++i) {
            data.writeByte(work[i].ticks());
            data.writeByte(motion[i]);
            for (int slot : new int[] {BOARD, MASK}) ItemStack.OPTIONAL_STREAM_CODEC.encode(data, at(i,slot).copyWithCount(1));
        }
    }
    @Override protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean res = super.readFromStream(data);
        for (int i = 0; i < lanes; ++i) {
            work[i].restore(data.readUnsignedByte());
            motion[i] = data.readUnsignedByte();
            for (int slot : new int[] {BOARD, MASK})
                visible[i * 4 + slot] = ItemStack.OPTIONAL_STREAM_CODEC.decode(data);
        }
        clientSyncTick = level == null ? 0L : level.getGameTime();
        return res;
    }
    // Expose two supplies and one product per head. Cards and templates remain in the machine.
    private final class Automation implements IItemHandler {
        private final int kind;
        Automation(int kind) { this.kind=kind; }
        private int real(int slot) {
            if (slot < 0 || slot >= getSlots()) throw new IndexOutOfBoundsException(slot);
            if(kind>=0) return slot*4+kind;
            return slot / 3 * 4 + (slot % 3 == 2 ? OUTPUT : slot % 3);
        }
        @Override public int getSlots() { return kind>=0?lanes:3*lanes; }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(real(slot)); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isItemValid(slot, stack) ? items.insertItem(real(slot), stack, simulate) : stack;
        }
        @Override public ItemStack extractItem(int slot, int count, boolean simulate) {
            int index=real(slot);
            return index%4==OUTPUT ? items.extractItem(index, count, simulate) : ItemStack.EMPTY;
        }
        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(real(slot)); }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            int index = real(slot);
            if (faults[index / 4] != null || index % 4 == OUTPUT || !items.isItemValid(index, stack)) return false;
            // Route mixed automation inputs by the installed mask. Manual insertion keeps the original mismatch rule.
            var mask = design(index / 4);
            if (lanes == 1) return true;
            return mask != null && Circuits.itemId(stack).toString().equals(index % 4 == BOARD ? mask.board() : mask.silicon());
        }
    }
}
