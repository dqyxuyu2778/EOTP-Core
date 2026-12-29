package dev.eotp.core.compat.essentiaarray;

import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.config.PowerUnit;
import appeng.api.networking.energy.IAEPowerStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** The native FE capability and AE tooltip read the same physical buffer. */
public final class ArrayCapacitor extends ArrayMember<ArrayCapacitor> implements IAEPowerStorage, IEnergyStorage {
    private static final int CAPACITY = 10_000_000;
    private static final String ENERGY = "bufferFE";
    private double storedFE;

    ArrayCapacitor(BlockPos pos, BlockState state) { super(EssentiaArray.CAPACITOR.get(), pos, state); }
    static double toAE(double fe) { return PowerUnit.FE.convertTo(PowerUnit.AE, fe); }
    private static double toFE(double ae) { return PowerUnit.AE.convertTo(PowerUnit.FE, ae); }

    @Override public int getEnergyStored() { return (int)storedFE; }
    @Override public int getMaxEnergyStored() { return CAPACITY; }
    @Override public boolean canExtract() { return false; }
    @Override public boolean canReceive() { return true; }
    @Override public int extractEnergy(int max, boolean simulate) { return 0; }
    @Override public int receiveEnergy(int max, boolean simulate) {
        int accepted = Math.clamp(max, 0, (int)(CAPACITY - storedFE));
        if (!simulate && accepted > 0) setCharge(storedFE + accepted);
        return accepted;
    }

    @Override public double getAECurrentPower() { return toAE(storedFE); }
    @Override public double getAEMaxPower() { return toAE(CAPACITY); }
    @Override public boolean isAEPublicPowerStorage() { return false; }
    @Override public AccessRestriction getPowerFlow() { return AccessRestriction.WRITE; }
    @Override public double injectAEPower(double amount, Actionable mode) {
        double accepted = Math.clamp(amount, 0, toAE(CAPACITY - storedFE));
        if (!mode.isSimulate() && accepted > 0) setCharge(storedFE + toFE(accepted));
        return amount - accepted;
    }
    @Override public double extractAEPower(double amount, Actionable mode, PowerMultiplier multiplier) {
        double taken = Math.clamp(multiplier.multiply(amount), 0, getAECurrentPower());
        if (!mode.isSimulate() && taken > 0) setCharge(storedFE - toFE(taken));
        return multiplier.divide(taken);
    }
    private void setCharge(double fe) {
        storedFE = Math.clamp(fe, 0, CAPACITY);
        setChanged();
    }
    @Override public void saveAdditional(CompoundTag tag, HolderLookup.Provider regs) {
        super.saveAdditional(tag, regs);
        tag.putDouble(ENERGY, storedFE);
    }
    @Override public void loadTag(CompoundTag tag, HolderLookup.Provider regs) {
        super.loadTag(tag, regs);
        storedFE = Math.clamp(tag.getDouble(ENERGY), 0, CAPACITY);
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (storedFE > 0) {
            var tag = new CompoundTag();
            tag.putDouble(ENERGY, storedFE);
            components.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }
    @Override protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        var data = components.get(DataComponents.CUSTOM_DATA);
        if (data != null) storedFE = Math.clamp(data.copyTag().getDouble(ENERGY), 0, CAPACITY);
    }
}
