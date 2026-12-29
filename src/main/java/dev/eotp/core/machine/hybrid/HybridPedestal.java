package dev.eotp.core.machine.hybrid;

import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import static dev.eotp.core.machine.hybrid.HybridStationBlock.Role;

/** Physical storage only. No ME interface. The core switches back to input when both outputs are empty. */
public final class HybridPedestal extends BlockEntityPedestal {
    final Role role;
    private BlockPos owner;
    private boolean output;

    HybridPedestal(BlockPos pos, BlockState state) {
        this(HybridInfusion.PEDESTAL_ENTITY.get(),pos,state);
    }

    HybridPedestal(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type,pos,state);
        role = ((HybridStationBlock)state.getBlock()).role;
    }

    public FluidStack liquid() { return tank.getFluid(); }
    boolean hasOutput() { return output; }
    boolean occupied() { return !getItem().isEmpty() || !tank.isEmpty(); }
    IItemHandler items() { return role == Role.FLUID ? null : itemHandler; }
    IFluidHandler fluids() { return role == Role.ITEM ? null : tank; }

    boolean reserved() {
        if (owner == null) return false;
        if (level == null || level.isClientSide || !level.hasChunkAt(owner)) return true;
        if (level.getBlockEntity(owner) instanceof HybridMatrix matrix && matrix.claims(worldPosition)) return true;
        release(owner);
        return false;
    }

    boolean heldBy(BlockPos pos) { return pos.equals(owner); }
    void claim(BlockPos pos) { owner = pos.immutable(); setChanged(); }
    void release(BlockPos pos) {
        if (heldBy(pos)) { owner = null; setChanged(); }
    }

    private final FluidTank tank = new FluidTank(HybridRecipe.CAPACITY) {
        @Override public boolean isFluidValid(FluidStack fluid) { return role == Role.FLUID && super.isFluidValid(fluid); }
        @Override public int fill(FluidStack fluid, FluidAction action) {
            return role == Role.FLUID && !reserved() ? super.fill(fluid,action) : 0;
        }
        @Override public FluidStack drain(int max, FluidAction action) {
            return max > 0 && !reserved() ? super.drain(max,action) : FluidStack.EMPTY;
        }
        @Override public FluidStack drain(FluidStack fluid, FluidAction action) {
            return !reserved() ? super.drain(fluid,action) : FluidStack.EMPTY;
        }
        @Override protected void onContentsChanged() {
            if (isEmpty() && getItem().isEmpty()) output = false;
            setChangedAndSync();
        }
    };

    private final IItemHandler itemHandler = new IItemHandler() {
        public int getSlots() { return 1; }
        public ItemStack getStackInSlot(int slot) { return slot == 0 ? getItem() : ItemStack.EMPTY; }
        public int getSlotLimit(int slot) { return slot != 0 ? 0 : output ? getItem().getMaxStackSize() : 1; }
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && role != Role.FLUID && !output && !stack.isEmpty();
        }
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot,stack) || !getItem().isEmpty() || reserved()) return stack;
            if (!simulate) setItem(stack.copyWithCount(1));
            return stack.copyWithCount(stack.getCount()-1);
        }
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 0 || amount < 1 || reserved()) return ItemStack.EMPTY;
            return take(amount,simulate);
        }
    };

    private ItemStack take(int amount, boolean simulate) {
        ItemStack current = getItem();
        if (current.isEmpty()) return ItemStack.EMPTY;
        int n = Math.min(amount,current.getCount());
        if (!simulate) {
            if (n == current.getCount() && tank.isEmpty()) output = false;
            setItem(current.copyWithCount(current.getCount()-n));
        }
        return current.copyWithCount(n);
    }

    void interact(Player player, InteractionHand hand) {
        if (reserved()) return;
        var held = player.getItemInHand(hand);
        if (fluids() != null && !held.isEmpty() && FluidUtil.interactWithFluidHandler(player,hand,tank)) return;
        if (role == Role.FLUID) return;
        if (!getItem().isEmpty()) {
            ItemHandlerHelper.giveItemToPlayer(player,take(Integer.MAX_VALUE,false));
        } else if (itemHandler.isItemValid(0,held)) {
            setItem(held.copyWithCount(1));
            held.consume(1,player);
        }
    }

    void consume(int millibuckets) {
        if (role == Role.FLUID) {
            tank.setFluid(liquid().copyWithAmount(liquid().getAmount()-millibuckets));
            setChangedAndSync();
        } else {
            clearContent();
        }
    }

    void finishOrdinary(ItemStack result) {
        tank.setFluid(FluidStack.EMPTY);
        output = !result.isEmpty();
        setItem(result);
    }

    void finish(HybridRecipe recipe) {
        output = true;
        tank.setFluid(recipe.fluidOutput().map(FluidStack::copy).orElse(FluidStack.EMPTY));
        setItem(recipe.output().map(ItemStack::copy).orElse(ItemStack.EMPTY));
    }

    void removed(ServerLevel server) {
        if (owner != null && server.hasChunkAt(owner) && server.getBlockEntity(owner) instanceof HybridMatrix matrix
                && matrix.claims(worldPosition)) matrix.abort(server);
        if (!getItem().isEmpty()) {
            Containers.dropItemStack(server, worldPosition.getX()+.5, worldPosition.getY()+1, worldPosition.getZ()+.5, getItem().copy());
            clearContent();
        }
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider regs) {
        super.saveAdditional(tag,regs);
        if (!tank.isEmpty()) tag.put("Liquid",liquid().save(regs));
        if (output) tag.putBoolean("Output",true);
        if (owner != null) tag.putLong("Matrix",owner.asLong());
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider regs) {
        super.loadAdditional(tag,regs);
        tank.setFluid(tag.contains("Liquid",Tag.TAG_COMPOUND) ?
                FluidStack.parseOptional(regs,tag.getCompound("Liquid")) : FluidStack.EMPTY);
        output = tag.getBoolean("Output") && occupied();
        owner = tag.contains("Matrix",Tag.TAG_LONG) ? BlockPos.of(tag.getLong("Matrix")) : null;
    }
}
