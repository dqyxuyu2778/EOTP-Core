package dev.eotp.core.fusion;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.ItemStackHandler;

/** A single physical input. No shared static inventory, forced chunks or independent recipe timer. */
public final class FusionInjector extends BlockEntity implements IEnergyStorage {
    private BlockPos owner;
    private UUID token;
    private int slot;
    final ItemStackHandler items = new ItemStackHandler(1) {
        @Override public int getSlotLimit(int slot) { return 1; }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot == 0 && !locked(); }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return locked() ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
        }
        @Override protected void onContentsChanged(int index) { update(); }
    };
    public FusionInjector(BlockPos p, BlockState state) { super(FusionMachines.EMITTERS.get(), p, state); }
    public Direction front() { return getBlockState().getValue(BlockStateProperties.FACING); }
    public ItemStack contents() { return items.getStackInSlot(0); }
    public ResourceLocation typeId() { return ((FusionMachines.Emitter)getBlockState().getBlock()).type; }
    FusionCore owner() {
        if (owner == null || level == null || !level.hasChunkAt(owner)) return null;
        if (level.getBlockEntity(owner) instanceof FusionCore core && !core.isRemoved()
                && (level.isClientSide || core.owns(token, slot, worldPosition))) return core;
        return null;
    }
    boolean locked() {
        if (owner == null) return false;
        if (level == null || level.isClientSide || !level.hasChunkAt(owner)) return true;
        if (owner() != null) return true;
        release(token); // Orphaned while its chunk was unloaded.
        return false;
    }
    void attach(BlockPos pos, UUID id, int index) {
        owner = pos.immutable();
        token = id;
        slot = index;
        update();
    }
    boolean belongs(BlockPos pos, UUID id, int index) {
        return pos.equals(owner) && id != null && id.equals(token) && slot == index;
    }
    void release(UUID id) {
        if (id == null || !id.equals(token)) return;
        owner = null;
        token = null;
        slot = 0;
        update();
    }
    void consume() {
        var left = contents().copy();
        left.shrink(1);
        items.setStackInSlot(0, left);
    }
    void destroy() {
        var core = owner();
        if (core != null) core.interrupted();
        ItemStack current = contents();
        items.setStackInSlot(0, ItemStack.EMPTY);
        if (!current.isEmpty()) Block.popResource(level, worldPosition, current);
    }
    private void update() {
        if (level == null || level.isClientSide || isRemoved()) return;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }
    @Override public int receiveEnergy(int requested, boolean simulate) {
        if (requested <= 0 || isRemoved() || level == null || level.isClientSide) return 0;
        FusionCore core = owner();
        return core == null ? 0 : core.receive(slot, requested, simulate);
    }
    @Override public int getMaxEnergyStored() {
        FusionCore core = owner();
        return core == null ? 0 : core.energyAt(slot, true);
    }
    @Override public int getEnergyStored() {
        FusionCore core = owner();
        return core == null ? 0 : core.energyAt(slot, false);
    }
    @Override public boolean canReceive() { return true; }
    @Override public boolean canExtract() { return false; }
    @Override public int extractEnergy(int request, boolean simulate) { return 0; }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider r) {
        super.saveAdditional(tag, r);
        tag.put("Material", items.serializeNBT(r));
        if (token != null && owner != null) {
            tag.putLong("Owner", owner.asLong());
            tag.putUUID("Batch", token);
            tag.putInt("Index", slot);
        }
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider r) {
        super.loadAdditional(tag, r);
        items.deserializeNBT(r, tag.getCompound("Material"));
        token = tag.hasUUID("Batch") ? tag.getUUID("Batch") : null;
        owner = token == null ? null : BlockPos.of(tag.getLong("Owner"));
        slot = tag.getInt("Index");
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
