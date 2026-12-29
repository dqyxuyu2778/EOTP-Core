package dev.eotp.core.compat.aurora;

import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** Expose only input fill and finished product drain to automation, on any face. */
final class ChamberPort implements IFluidHandler {
    final FluidTank input;
    final FluidTank output;
    ChamberPort(int capacity, Predicate<FluidStack> inputFilter, Runnable dirty, boolean hasOutput) {
        input = new FluidTank(capacity,inputFilter) {
            @Override protected void onContentsChanged() { dirty.run(); }
        };
        output = hasOutput ? new FluidTank(capacity) {
            @Override protected void onContentsChanged() { dirty.run(); }
        } : null;
    }
    private FluidTank tank(int i) {
        if (i == 0) return input;
        if (i == 1 && output != null) return output;
        throw new IndexOutOfBoundsException(i);
    }
    public int getTanks() { return output==null ? 1 : 2; }
    public FluidStack getFluidInTank(int i) { return tank(i).getFluid(); }
    public int getTankCapacity(int i) { return tank(i).getCapacity(); }
    public boolean isFluidValid(int i, FluidStack stack) { return i==0 && input.isFluidValid(stack); }
    public int fill(FluidStack incoming, FluidAction action) { return input.fill(incoming,action); }
    public FluidStack drain(FluidStack stack,FluidAction action) {
        return output==null ? FluidStack.EMPTY : output.drain(stack,action);
    }
    public FluidStack drain(int amount, FluidAction action) {
        return output==null ? FluidStack.EMPTY : output.drain(amount,action);
    }
    void save(CompoundTag tag,HolderLookup.Provider registry) {
        tag.put("Feed",input.writeToNBT(registry,new CompoundTag()));
        if (output!=null) tag.put("Product",output.writeToNBT(registry,new CompoundTag()));
    }
    void load(CompoundTag tag,HolderLookup.Provider registry) {
        input.readFromNBT(registry,tag.getCompound("Feed"));
        if (output!=null) output.readFromNBT(registry,tag.getCompound("Product"));
    }
}
