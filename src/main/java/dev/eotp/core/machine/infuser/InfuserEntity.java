package dev.eotp.core.machine.infuser;

import static dev.eotp.core.machine.infuser.InfuserLogic.*;
import java.util.EnumMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

final class InfuserEntity extends BlockEntity {
    static final int WORK = 0, SUPPLY = 1, RESULT = 2, BATTERY = 3, INSTALL = 4, TAKE = 5, SPEED = 6, ENERGY = 7;
    private static final Direction[] DIRECTIONS = Direction.values();
    private final EnumMap<Direction,BlockCapabilityCache<IItemHandler,Direction>> neighbors = new EnumMap<>(Direction.class);
    private final Port[] ports = new Port[7];
    private final Cell cell = new Cell();
    long config = DEFAULTS;
    private final InfuserBatch batch = new InfuserBatch(this::setChanged);
    int draw;
    private int nextSide;

    final ItemStackHandler items = new ItemStackHandler(8) {
        @Override public int getSlotLimit(int slot) {
            return switch (slot) {
                case BATTERY -> 1;
                case SPEED, ENERGY, INSTALL -> LIMIT;
                default -> 64;
            };
        }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            if (stack.isEmpty()) return false;
            return switch (slot) {
                case WORK -> level != null && InfusionRecipes.of(level).acceptsItem(stack);
                case SUPPLY -> level != null && InfusionRecipes.of(level).acceptsMaterial(stack);
                case BATTERY -> {
                    var storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
                    yield storage != null && storage.canExtract();
                }
                case INSTALL -> {
                    int i = InfuserUpgrades.index(stack);
                    yield i != -1 && installed(i) < LIMIT;
                }
                default -> false;
            };
        }
        @Override protected void onContentsChanged(int slot) {
            slotChanged(slot);
        }
    };
    final FluidTank tank = new FluidTank(TANK_MB, stack -> level != null && InfusionRecipes.of(level).acceptsFluid(stack)) {
        @Override protected void onContentsChanged() { batch.invalidate(); InfuserEntity.this.setChanged(); }
    };

    private final class Cell extends EnergyStorage {
        Cell() { super(CAPACITY_FE, CAPACITY_FE, 0); }
        @Override public int receiveEnergy(int request, boolean simulate) {
            if (request <= 0) return 0;
            int received = super.receiveEnergy(request, simulate);
            if (received > 0 && !simulate) setChanged();
            return received;
        }
        void spend(int cost) { energy -= cost; setChanged(); }
        void load(int stored) { energy = Math.clamp(stored, 0, capacity); }
    }

    InfuserEntity(BlockPos pos, BlockState state) { super(MetallurgicInfuser.ENTITY.get(), pos, state); }
    // A menu may merge a stack by updating its count in place instead of calling insertItem.
    void slotChanged(int slot) {
        if (slot == WORK) batch.invalidate();
        setChanged();
    }
    int stored() { return cell.getEnergyStored(); }
    int installed(int index) { return items.getStackInSlot(SPEED + index).getCount(); }
    Rates rates() { return InfuserUpgrades.rates(installed(0), installed(1)); }
    int progressPermille() { return batch.progressPermille(); }

    // The two internal stacks preserve item components on uninstall, machine break and reload.
    private boolean moveUpgrade(int source, int target, int max) {
        ItemStack from = items.getStackInSlot(source), to = items.getStackInSlot(target);
        int count = movable(from.getCount(), to.getCount(), Math.min(items.getSlotLimit(target), from.getMaxStackSize()),
                max, to.isEmpty() || ItemStack.isSameItemSameComponents(from, to));
        if (count <= 0) return false;
        ItemStack moved = items.extractItem(source, count, false);
        items.setStackInSlot(target, moved.copyWithCount(to.getCount() + moved.getCount()));
        return true;
    }
    private void install() {
        var input = items.getStackInSlot(INSTALL);
        if (input.isEmpty()) return;
        int type = InfuserUpgrades.index(input);
        if (type >= 0) moveUpgrade(INSTALL, SPEED + type, LIMIT);
    }
    void action(int command) {
        if (command == DUMP) {
            if (!tank.isEmpty()) {
                tank.drain(TANK_MB, FluidAction.EXECUTE);
                batch.resetWork();
            }
        } else if (command == REMOVE_SPEED || command == REMOVE_ENERGY) {
            moveUpgrade(command == REMOVE_SPEED ? SPEED : ENERGY, TAKE, 1);
        } else {
            long next = change(config, command);
            if (next == config) return;
            config = next;
            invalidateCapabilities();
            setChanged();
        }
    }
    private void discharge() {
        ItemStack stack = items.getStackInSlot(BATTERY);
        if (stack.isEmpty() || stored() == CAPACITY_FE) return;
        var battery = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (battery != null && battery.canExtract())
            cell.receiveEnergy(battery.extractEnergy(CAPACITY_FE - stored(), false), false);
    }
    static void tick(Level level, BlockPos pos, BlockState state, InfuserEntity be) {
        be.install();
        be.discharge();
        boolean powered = redstone(be.config) != 0 && level.hasNeighborSignal(pos);
        be.draw = 0;
        boolean runningAllowed = enabled(be.config, powered);
        if (runningAllowed && !be.items.getStackInSlot(SUPPLY).isEmpty() && be.tank.getSpace() > 0)
            InfuserBatch.convert(be.items, be.tank, InfusionRecipes.of(level));
        if (be.items.getStackInSlot(WORK).isEmpty() || be.tank.isEmpty()) {
            be.batch.resetWork();
        } else {
            be.draw = be.batch.step(be.items, be.tank, InfusionRecipes.of(level), be.rates(), runningAllowed, be.stored());
            if (be.draw > 0) be.cell.spend(be.draw);
        }
        boolean running = be.draw > 0;
        if (running != state.getValue(BlockStateProperties.LIT))
            level.setBlock(pos, state.setValue(BlockStateProperties.LIT, running), Block.UPDATE_CLIENTS);
        if (auto(be.config) && !be.items.getStackInSlot(RESULT).isEmpty() && level.getGameTime() % 5 == 0)
            be.eject((ServerLevel) level);
    }

    private int relative(Direction world) {
        Direction front = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (world == Direction.UP) return 0;
        if (world == Direction.DOWN) return 5;
        if (world == front.getClockWise()) return 1; // looking at the front
        if (world == front) return 2;
        return world == front.getCounterClockWise() ? 3 : 4;
    }
    private int portMode(Direction side, int type) {
        return side == null ? (type == ITEM ? BOTH : INPUT) : mode(config, type, relative(side));
    }
    IEnergyStorage energyPort(Direction side) { return portMode(side, POWER) == OFF ? null : cell; }
    IFluidHandler fluidPort(Direction side) { return portMode(side, FLUID) == OFF ? null : inlet; }
    IItemHandler itemPort(Direction side) {
        if (portMode(side, ITEM) == OFF) return null;
        int key = side == null ? 6 : side.ordinal();
        return ports[key] != null ? ports[key] : (ports[key] = new Port(side));
    }
    private final class Port implements IItemHandler {
        private final Direction side;
        private Port(Direction side) { this.side = side; }
        @Override public int getSlots() { return 3; }
        @Override public ItemStack getStackInSlot(int slot) {
            int io = portMode(side, ITEM);
            return allowed(io, slot, false) || allowed(io, slot, true) ? items.getStackInSlot(slot) : ItemStack.EMPTY;
        }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) return stack;
            return items.insertItem(slot, stack, simulate);
        }
        @Override public ItemStack extractItem(int slot, int count, boolean simulate) {
            return allowed(portMode(side, ITEM), slot, true) && count > 0 ? items.extractItem(slot, count, simulate) : ItemStack.EMPTY;
        }
        @Override public int getSlotLimit(int slot) { return slot >= 0 && slot < 3 ? items.getSlotLimit(slot) : 0; }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return allowed(portMode(side, ITEM), slot, false) && items.isItemValid(slot, stack);
        }
    }
    private final IFluidHandler inlet = new IFluidHandler() {
        @Override public int getTanks() { return 1; }
        @Override public int getTankCapacity(int i) { return TANK_MB; }
        @Override public FluidStack getFluidInTank(int i) { return tank.getFluid(); }
        @Override public boolean isFluidValid(int i, FluidStack f) { return i == 0 && tank.isFluidValid(f); }
        @Override public int fill(FluidStack f, FluidAction action) { return tank.fill(f, action); }
        @Override public FluidStack drain(int mb, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(FluidStack f, FluidAction action) { return FluidStack.EMPTY; }
    };
    private void eject(ServerLevel server) {
        for (int i = 0; i < 6; i++) {
            var out = DIRECTIONS[(i + nextSide) % 6];
            if (!outputs(config, relative(out))) continue;
            var cache = neighbors.get(out);
            if (cache == null || cache.level() != server) {
                cache = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, server, worldPosition.relative(out), out.getOpposite());
                neighbors.put(out, cache);
            }
            var handler = cache.getCapability();
            if (handler == null) continue;
            var before = items.getStackInSlot(RESULT);
            var remainder = ItemHandlerHelper.insertItemStacked(handler, before.copy(), false);
            if (remainder.getCount() >= before.getCount()) continue;
            items.setStackInSlot(RESULT, remainder);
            nextSide = (out.ordinal() + 1) % 6;
            return;
        }
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider access) {
        super.saveAdditional(tag, access);
        tag.put("Items", items.serializeNBT(access));
        tag.put("Infusate", tank.writeToNBT(access, new CompoundTag()));
        tag.putInt("FE", stored());
        tag.putLong("Ports", config);
        batch.save(tag, access);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider access) {
        super.loadAdditional(tag, access);
        CompoundTag saved = tag.getCompound("Items");
        saved.putInt("Size", 8);
        items.deserializeNBT(access, saved);
        tank.readFromNBT(access, tag.getCompound("Infusate"));
        cell.load(tag.getInt("FE"));
        config = tag.contains("Ports") ? sanitize(tag.getLong("Ports")) : DEFAULTS;
        batch.load(tag, access);
    }
}
