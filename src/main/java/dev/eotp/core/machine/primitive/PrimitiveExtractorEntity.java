package dev.eotp.core.machine.primitive;

import dev.eotp.core.machine.processing.WorkCycle;
import dev.eotp.core.machine.processing.MachineOutputs;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class PrimitiveExtractorEntity extends BlockEntity {
    static final int WORK_INTERVAL = 20;
    static final int SOURCE_COST = 10;
    // Same search range as an Ars Nouveau imbuement chamber.
    private static final int SOURCE_RANGE = 2;
    private int paidTicks;
    private boolean needsSource;
    private long nextSourceCheck;
    static final int CAPACITY = 16000;
    private static final Direction[] SIDES = Direction.values();
    private final RecipeManager.CachedCheck<ExtractionRecipe.Medium, ExtractionRecipe> lookup = RecipeManager.createCheck(ExtractionRecipe.TYPE.get());
    final ItemStackHandler items = new ItemStackHandler(1) {
        @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    final FluidTank tank = new FluidTank(CAPACITY) {
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public boolean isFluidValid(FluidStack stack) { return false; }
        @Override protected void onContentsChanged() { setChanged(); }
    };
    ExtractionRecipe current;
    private ResourceLocation activeId;
    final WorkCycle cycle = new WorkCycle();
    boolean blocked;
    boolean autoEject;
    int sideMask = 63;
    private int firstSide;
    private final AdjacentOutputs<IItemHandler> itemOutputs = new AdjacentOutputs<>(Capabilities.ItemHandler.BLOCK);
    private final AdjacentOutputs<IFluidHandler> fluidOutputs = new AdjacentOutputs<>(Capabilities.FluidHandler.BLOCK);
    private BlockState lastMedium;
    private java.lang.ref.WeakReference<java.util.Collection<?>> recipeView;
    private final BlockPos below;
    PrimitiveExtractorEntity(BlockPos pos, BlockState state) {
        super(PrimitiveExtractor.ENTITY.get(), pos, state);
        below = worldPosition.below();
    }

    static void tick(Level level, BlockPos pos, BlockState state, PrimitiveExtractorEntity be) {
        if (be.autoEject && level.getGameTime() % 5 == 0) be.eject(level);
        var medium = level.getBlockState(be.below);
        be.updateRecipe(level, medium);
        be.blocked = be.current != null && !be.hasRoom(be.current);
        if (be.current == null || be.blocked) return;
        if (!be.useWorkTick(level, pos)) return;
        // Progress is persisted, but only inventory changes need comparator updates.
        level.blockEntityChanged(pos);
        if (!be.cycle.advance(be.current.duration(), 1)) return;
        be.cycle.clear();
        double chance = be.current.breakChance();
        if (chance > 0 && (chance == 1 || level.random.nextDouble() < chance) && !be.removeMedium(level, be.below, medium)) return;
        be.current.output().ifLeft(be::storeItem).ifRight(be::storeFluid);
    }
    private void updateRecipe(Level level, BlockState medium) {
        // ExtractionRecipe.matches only reads the canonical block state. Reloading replaces
        // the recipe map even if KubeJS reuses the RecipeManager and the same recipe id.
        var view = level.getRecipeManager().getRecipes();
        boolean reloaded = recipeView == null || !recipeView.refersTo(view);
        if (!reloaded && medium == lastMedium) return;
        var match = lookup.getRecipeFor(new ExtractionRecipe.Medium(medium), level).orElse(null);
        ResourceLocation id = match == null ? null : match.id();
        if (!java.util.Objects.equals(id, activeId) || (current != null && match != null && current != match.value())) {
            activeId = id;
            cycle.clear();
            setChanged();
        }
        current = match == null ? null : match.value();
        lastMedium = medium;
        if (reloaded) recipeView = new java.lang.ref.WeakReference<>(view);
    }

    private boolean useWorkTick(Level level, BlockPos pos) {
        if (!current.requiresSource()) {
            needsSource = false;
            return true;
        }
        if (paidTicks == 0) {
            if (level.getGameTime() < nextSourceCheck) return false;
            var providers = com.hollingsworth.arsnouveau.api.util.SourceUtil.takeSourceMultipleWithParticles(
                    pos, level, SOURCE_RANGE, SOURCE_COST);
            if (providers == null || providers.isEmpty()) {
                needsSource = true;
                nextSourceCheck = level.getGameTime() + 5;
                return false;
            }
            paidTicks = WORK_INTERVAL;
            needsSource = false;
        }
        paidTicks--;
        return true;
    }
    String statusKey() {
        if (current == null) return "waiting";
        if (blocked) return "blocked";
        return needsSource ? "needs_source" : "running";
    }
    private boolean hasRoom(ExtractionRecipe recipe) {
        var stored = items.getStackInSlot(0);
        return recipe.output().map(item -> tank.isEmpty() && MachineOutputs.fits(items, 0, item),
            fluid -> stored.isEmpty() && (tank.isEmpty() || FluidStack.isSameFluidSameComponents(tank.getFluid(), fluid))
                && fluid.getAmount() <= CAPACITY - tank.getFluidAmount());
    }
    private void storeItem(ItemStack result) {
        MachineOutputs.put(items, 0, result);
    }
    private void storeFluid(FluidStack result) {
        tank.setFluid(result.copyWithAmount(tank.getFluidAmount() + result.getAmount()));
        setChanged(); // FluidTank.setFluid does not call onContentsChanged.
    }
    private boolean removeMedium(Level level, BlockPos pos, BlockState medium) {
        if (current.input().left().isPresent()) return level.removeBlock(pos, false);
        if (medium.hasProperty(BlockStateProperties.WATERLOGGED) && medium.getValue(BlockStateProperties.WATERLOGGED))
            return level.setBlockAndUpdate(pos, medium.setValue(BlockStateProperties.WATERLOGGED, false));
        if (medium.is(medium.getFluidState().createLegacyBlock().getBlock()))
            return level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        // Some mods store fluid inside a host block with their own pickup contract.
        return medium.getBlock() instanceof net.minecraft.world.level.block.BucketPickup pickup
                && !pickup.pickupBlock(null, level, pos, medium).isEmpty();
    }
    @Override public void setRemoved() {
        itemOutputs.clear();
        fluidOutputs.clear();
        super.setRemoved();
    }

    private void eject(Level level) {
        if (sideMask == 0 || (items.getStackInSlot(0).isEmpty() && tank.isEmpty())) return;
        for (int offset = 0; offset < SIDES.length; offset++) {
            Direction side = SIDES[(firstSide + offset) % SIDES.length];
            if (!enabled(side)) continue;
            var stored = items.getStackInSlot(0);
            if (!stored.isEmpty()) {
                var target = itemOutputs.get(level, worldPosition, side);
                if (target != null && target != items) {
                    var remaining = ItemHandlerHelper.insertItemStacked(target, stored.copy(), false);
                    int sent = stored.getCount() - remaining.getCount();
                    if (sent > 0) items.extractItem(0, sent, false);
                }
            }
            if (!tank.isEmpty()) {
                var target = fluidOutputs.get(level, worldPosition, side);
                if (target != null && target != tank) {
                    int sent = target.fill(tank.getFluid().copy(), FluidAction.EXECUTE);
                    if (sent > 0) tank.drain(sent, FluidAction.EXECUTE);
                }
            }
            if (items.getStackInSlot(0).isEmpty() && tank.isEmpty()) break;
        }
        firstSide = (firstSide + 1) % SIDES.length;
    }
    boolean enabled(Direction side) { return (sideMask & (1 << side.ordinal())) != 0; }
    void toggleSide(Direction side) { sideMask ^= 1 << side.ordinal(); setChanged(); }
    void toggleEject() { autoEject = !autoEject; setChanged(); }
    boolean fluidDisplay() {
        return !tank.isEmpty() || (items.getStackInSlot(0).isEmpty() && current != null && current.output().right().isPresent());
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Item", items.serializeNBT(registries));
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("Time", cycle.ticks());
        tag.putInt("PaidWorkTicks", paidTicks);
        if (activeId != null) tag.putString("Recipe", activeId.toString());
        tag.putBoolean("AutoEject", autoEject);
        tag.putInt("Sides", sideMask);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Item"));
        tank.readFromNBT(registries, tag.getCompound("Tank"));
        cycle.restore(tag.getInt("Time"));
        paidTicks = Math.clamp(tag.getInt("PaidWorkTicks"), 0, WORK_INTERVAL - 1);
        activeId = ResourceLocation.tryParse(tag.getString("Recipe"));
        lastMedium = null;
        current = null;
        recipeView = null;
        sideMask = tag.contains("Sides") ? tag.getInt("Sides") & 63 : 63;
        autoEject = tag.getBoolean("AutoEject");
    }
}
