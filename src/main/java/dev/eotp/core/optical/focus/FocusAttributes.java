package dev.eotp.core.optical.focus;

import java.util.List;
import net.lpcamors.optical.recipes.FocusingRecipe;
import net.lpcamors.optical.recipes.FocusingRecipeParams;

/** Stored on the optical parameters, including the parameters nested in a Create step. */
public interface FocusAttributes {
    List<String> eotp$attributes();
    void eotp$attributes(List<String> ids);

    static List<String> of(FocusingRecipeParams params) {
        return ((FocusAttributes) params).eotp$attributes();
    }

    static List<String> of(FocusingRecipe recipe) {
        return of(recipe.getParams());
    }
}
