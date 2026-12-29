package dev.eotp.core.machine.primitive;

import java.lang.ref.WeakReference;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

final class PackerRecipes {
    // Share only the structural filter. Recipe.matches, assemble and remainders are live:
    // a modded recipe can depend on components, the level or the current time.
    private record Candidates(WeakReference<Collection<?>> view, List<RecipeHolder<CraftingRecipe>> rows) {}
    private static final Map<RecipeManager, Candidates> CANDIDATES = new WeakHashMap<>();

    static synchronized List<RecipeHolder<CraftingRecipe>> candidates(RecipeManager manager) {
        var view = manager.getRecipes();
        var current = CANDIDATES.get(manager);
        if (current == null || !current.view.refersTo(view)) {
            var rows = manager.getAllRecipesFor(RecipeType.CRAFTING).stream()
                    .filter(holder -> eligible(holder.value())).toList();
            current = new Candidates(new WeakReference<>(view), rows);
            CANDIDATES.put(manager, current);
        }
        return current.rows;
    }

    private RecipeHolder<CraftingRecipe> lastRecipe;
    private ItemStack lastInput = ItemStack.EMPTY;

    static boolean eligible(CraftingRecipe recipe) {
        var slots = recipe.getIngredients();
        return !recipe.isSpecial() && slots.size() == 9 && slots.stream().noneMatch(Ingredient::isEmpty);
    }

    static CraftingInput grid(ItemStack input) {
        return CraftingInput.of(3, 3, Collections.nCopies(9, input.copyWithCount(1)));
    }

    static ItemStack assemble(CraftingRecipe recipe, CraftingInput grid, Level level) {
        if (!recipe.matches(grid, level)) return ItemStack.EMPTY;
        var result = recipe.assemble(grid, level.registryAccess());
        if (result.getCount() != 1) return ItemStack.EMPTY;
        for (var remainder : recipe.getRemainingItems(grid))
            if (!remainder.isEmpty()) return ItemStack.EMPTY;
        return result;
    }

    ItemStack result(Level level, ItemStack input) {
        var manager = level.getRecipeManager();
        var grid = grid(input);
        if (lastRecipe != null && ItemStack.isSameItemSameComponents(input, lastInput)
                && manager.byKey(lastRecipe.id()).orElse(null) == lastRecipe) {
            var cached = assemble(lastRecipe.value(), grid, level);
            if (!cached.isEmpty()) return cached;
        }
        lastRecipe = null;
        for (var holder : candidates(manager)) {
            var result = assemble(holder.value(), grid, level);
            if (!result.isEmpty()) {
                lastRecipe = holder;
                lastInput = input.copyWithCount(1);
                return result;
            }
        }
        return ItemStack.EMPTY;
    }
}
