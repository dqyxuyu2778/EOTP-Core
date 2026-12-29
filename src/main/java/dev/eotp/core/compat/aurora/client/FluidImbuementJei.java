package dev.eotp.core.compat.aurora.client;

import com.hollingsworth.arsnouveau.client.jei.ImbuementRecipeCategory;
import com.hollingsworth.arsnouveau.common.crafting.recipes.ImbuementRecipe;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.item.crafting.Ingredient;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.FluidImbuement;
import dev.eotp.core.compat.aurora.FluidImbuementRecipe;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Read the same holders the chamber processes, including datapack replacements. */
@JeiPlugin
public final class FluidImbuementJei implements IModPlugin {
    private static final RecipeType<RecipeHolder<FluidImbuementRecipe>> TYPE =
            RecipeType.createRecipeHolderType(EOTPCore.id(FluidImbuementRecipe.ID));
    @Override public ResourceLocation getPluginUid(){return EOTPCore.id("fluid_imbuement_jei");}
    @Override public void registerCategories(IRecipeCategoryRegistration r){
        r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r){
        r.addRecipeCatalyst(new ItemStack(FluidImbuement.BLOCK.get()),TYPE);
    }
    @Override public void registerRecipes(IRecipeRegistration r){
        var level=Minecraft.getInstance().level;
        if (level!=null) r.addRecipes(TYPE,level.getRecipeManager().getAllRecipesFor(FluidImbuementRecipe.TYPE.get()));
    }
    private static final class Category implements IRecipeCategory<RecipeHolder<FluidImbuementRecipe>> {
        private final IDrawable icon;
        private final ImbuementRecipeCategory chamber;
        // Native draw reads only the source cost. These display adapters never
        // enter the recipe manager and live only for this JEI registration.
        private final Map<RecipeHolder<FluidImbuementRecipe>, RecipeHolder<ImbuementRecipe>> labels =
                new IdentityHashMap<>();

        private Category(IGuiHelper gui) {
            icon = gui.createDrawableItemStack(new ItemStack(FluidImbuement.BLOCK.get()));
            chamber = new ImbuementRecipeCategory(gui);
        }

        @Override public RecipeType<RecipeHolder<FluidImbuementRecipe>> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return FluidImbuement.BLOCK.get().getName(); }
        @Override public IDrawable getIcon() { return icon; }
        @SuppressWarnings("removal") // Ars Nouveau 5.13 still provides its canvas via this JEI hook.
        @Override public IDrawable getBackground() { return chamber.getBackground(); }
        @Override public int getWidth() { return chamber.getWidth(); }
        @Override public int getHeight() { return chamber.getHeight(); }

        @Override public void setRecipe(IRecipeLayoutBuilder b, RecipeHolder<FluidImbuementRecipe> h, IFocusGroup f) {
            var recipe = h.value();
            // MultiInputCategory.setRecipe hardcodes Ingredient and ITEM_STACK.
            // Keep its exact anchors but expose actual liquid ingredients to JEI.
            b.addInputSlot(48, 45).setFluidRenderer(recipe.input().getAmount(), false, 16, 16)
                    .addIngredient(NeoForgeTypes.FLUID_STACK, recipe.input().copy());
            b.addOutputSlot(86, 10).setFluidRenderer(recipe.output().getAmount(), false, 16, 16)
                    .addIngredient(NeoForgeTypes.FLUID_STACK, recipe.output().copy());
        }

        @Override public void draw(RecipeHolder<FluidImbuementRecipe> h, IRecipeSlotsView slots, GuiGraphics g,
                                   double x, double y) {
            var label = labels.computeIfAbsent(h, holder -> new RecipeHolder<>(holder.id(),
                    new ImbuementRecipe(holder.id(), Ingredient.EMPTY, ItemStack.EMPTY, holder.value().source())));
            chamber.draw(label, slots, g, x, y);
        }
    }
}
