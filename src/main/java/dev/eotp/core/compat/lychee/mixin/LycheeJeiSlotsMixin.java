package dev.eotp.core.compat.lychee.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.eotp.core.compat.lychee.LycheePages;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import snownee.lychee.compat.recipeviewer.category.RvCategory;
import snownee.lychee.compat.recipeviewer.category.RvCategoryLayoutBuilder;
import snownee.lychee.compat.recipeviewer.jei.category.RvCategoryAdapter;
import snownee.lychee.util.context.LycheeContext;
import snownee.lychee.util.recipe.ILycheeRecipe;

/** Lychee 6.7.3 exposes only ingredient/action groups to a category. Borrow JEI's real builder
 * at that call, preserving the adapter's own block and fluid indexing immediately afterwards. */
@Mixin(value = RvCategoryAdapter.class, remap = false)
abstract class LycheeJeiSlotsMixin {
    @WrapOperation(method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At(value = "INVOKE", target = "Lsnownee/lychee/compat/recipeviewer/category/RvCategory;configureLayout(Lsnownee/lychee/compat/recipeviewer/category/RvCategoryLayoutBuilder;Lnet/minecraft/world/item/crafting/RecipeHolder;)V"))
    private <R extends ILycheeRecipe<LycheeContext>> void eotp$bindConversionSlots(
            RvCategory<R> category, RvCategoryLayoutBuilder<R> builder, RecipeHolder<R> recipe,
            Operation<Void> original, @Local(argsOnly = true) IRecipeLayoutBuilder slots) {
        if (!LycheePages.bindSlots(category, builder, recipe, slots)) original.call(category, builder, recipe);
    }
}
