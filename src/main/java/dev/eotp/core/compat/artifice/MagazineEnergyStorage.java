package dev.eotp.core.compat.artifice;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** The accessory owns its energy, including while inside the native gun container. */
public final class MagazineEnergyStorage implements IEnergyStorage {
    private final ItemStack stack;
    public MagazineEnergyStorage(ItemStack stack) { this.stack = stack; }
    public int getEnergyStored() { return Math.clamp(stack.getOrDefault(ArtificeContent.ENERGY.get(), 0), 0, getMaxEnergyStored()); }
    public int getMaxEnergyStored() { return EnergyMagazineItem.CAPACITY; }
    public int receiveEnergy(int requested, boolean simulate) {
        int accepted = Math.min(Math.max(0, requested), getMaxEnergyStored() - getEnergyStored());
        if (!simulate && accepted > 0) stack.set(ArtificeContent.ENERGY.get(), getEnergyStored() + accepted);
        return accepted;
    }
    public int extractEnergy(int requested, boolean simulate) { return 0; }
    public boolean canExtract() { return false; }
    public boolean canReceive() { return true; }
    public boolean payReload(boolean simulate) {
        int stored = getEnergyStored();
        if (stored < EnergyMagazineItem.RELOAD_COST) return false;
        if (!simulate) stack.set(ArtificeContent.ENERGY.get(), stored - EnergyMagazineItem.RELOAD_COST);
        return true;
    }
}
