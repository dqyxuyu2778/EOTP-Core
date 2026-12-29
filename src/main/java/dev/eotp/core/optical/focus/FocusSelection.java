package dev.eotp.core.optical.focus;

import java.util.List;
import java.util.Optional;
import net.lpcamors.optical.recipes.FocusingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

/** Prefer the most specific matching lens combination, preserving native order for ties. */
public final class FocusSelection {
    private FocusSelection() {}

    public static Optional<RecipeHolder<FocusingRecipe>> best(List<RecipeHolder<FocusingRecipe>> candidates,
                                                              RecipeWrapper input, Level level, boolean sequence) {
        RecipeHolder<FocusingRecipe> best = null;
        int score = -1;
        for (var holder : candidates) {
            var recipe = holder.value();
            int size = FocusAttributes.of(recipe).size();
            if (size <= score) continue;
            // Legacy assembly steps are selected by Create's step and item checks alone.
            // Attributed steps also check the optional filter and the complete current beam.
            if ((!sequence || size != 0) && !recipe.matches(input, level)) continue;
            best = holder;
            score = size;
        }
        return Optional.ofNullable(best);
    }
}
