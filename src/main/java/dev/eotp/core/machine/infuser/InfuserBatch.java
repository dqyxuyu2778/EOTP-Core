package dev.eotp.core.machine.infuser;

import dev.eotp.core.machine.processing.MachineOutputs;
import dev.eotp.core.machine.processing.WorkCycle;
import static dev.eotp.core.machine.infuser.InfuserEntity.*;
import static dev.eotp.core.machine.infuser.InfuserLogic.*;

import java.util.Objects;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;

/** One in-flight operation, independent of world lookup and menu lifetime. */
final class InfuserBatch {
    private ResourceLocation recipeId;
    private final WorkCycle cycle = new WorkCycle();
    private InfusionRecipes.Index index;
    private RecipeHolder<InfusionRecipes.Infusing> current;
    private boolean dirty = true;
    private final Runnable changed;
    InfuserBatch(Runnable changed) { this.changed = changed; }
    void invalidate() { dirty = true; }
    int progressPermille() {
        return current == null ? 0 : cycle.permille(current.value().duration());
    }

    static void convert(ItemStackHandler items, FluidTank tank, InfusionRecipes.Index recipes) {
        var supply = items.getStackInSlot(SUPPLY);
        for (var holder : recipes.conversions()) {
            var recipe = holder.value();
            if (!recipe.input().test(supply)) continue;
            var output = recipe.output();
            if (!MachineOutputs.fits(tank, output)) continue;
            tank.fill(output, FluidAction.EXECUTE);
            items.extractItem(SUPPLY, recipe.input().count(), false);
            return;
        }
    }
    void resetWork() {
        if (recipeId != null || cycle.progress() > 0) changed.run();
        cycle.clear();
        recipeId = null;
        current = null;
        dirty = true;
    }
    int step(ItemStackHandler items, FluidTank tank, InfusionRecipes.Index recipes,
             Rates modifiers, boolean runningAllowed, int stored) {
        var work = items.getStackInSlot(WORK);
        if (work.isEmpty() || tank.isEmpty()) {
            resetWork();
            return 0;
        }
        if (dirty || recipes != index || current != null && (!current.value().input().test(work)
                || !current.value().fluid().test(tank.getFluid()))) {
            RecipeHolder<InfusionRecipes.Infusing> selected = null;
            for (var holder : recipes.infusions()) {
                var recipe = holder.value();
                if (recipe.input().test(work) && recipe.fluid().test(tank.getFluid())) {
                    selected = holder;
                    break;
                }
            }
            ResourceLocation id = selected == null ? null : selected.id();
            if (!Objects.equals(id, recipeId) || current != null && selected != current) {
                cycle.clear();
                changed.run();
            }
            index = recipes;
            dirty = false;
            recipeId = id;
            current = selected;
        }
        if (current == null) return 0;
        var recipe = current.value();
        ItemStack result = recipe.output();
        boolean room = MachineOutputs.fits(items, RESULT, result);
        int cost = modifiers.fee(recipe.power());
        if (!canWork(runningAllowed, room, stored, cost)) return 0;
        if (!cycle.advance(recipe.duration(), modifiers.speed())) return cost;
        items.extractItem(WORK, recipe.input().count(), false);
        tank.drain(recipe.fluid().amount(), FluidAction.EXECUTE);
        MachineOutputs.put(items, RESULT, result);
        resetWork();
        return cost;
    }


    void save(CompoundTag tag, HolderLookup.Provider registries) {
        if (recipeId != null) {
            tag.putString("Recipe", recipeId.toString());
            cycle.save(tag, registries);
        }
    }
    void load(CompoundTag tag, HolderLookup.Provider registries) {
        recipeId = tag.contains("Recipe") ? ResourceLocation.tryParse(tag.getString("Recipe")) : null;
        if (recipeId != null) cycle.load(tag, registries);
        else cycle.clear();
        current = null;
        index = null;
        dirty = true;
    }
}
