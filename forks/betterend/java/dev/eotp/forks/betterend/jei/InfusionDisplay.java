package dev.eotp.forks.betterend.jei;

import dev.eotp.core.dimension.machine.EndInfusionRecipe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

public class InfusionDisplay {
    public final RecipeHolder<EndInfusionRecipe> recipe;
    public final int time;

    public InfusionDisplay(RecipeHolder<EndInfusionRecipe> recipe) {
        this.recipe = recipe;
        this.time = recipe.value().time();
    }

    public List<Ingredient> getIngredients() {
        return recipe.value().getIngredients();
    }

    public ResourceLocation getId() {
        return recipe.id();
    }
}
