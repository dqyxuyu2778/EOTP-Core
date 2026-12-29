package dev.eotp.core.integration.ae2.mixin.jei;

import appeng.recipes.transform.TransformRecipe;
import dev.eotp.core.integration.ae2.client.NebulaTransformView;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The integration is optional. The TOML gate + client section prevent loading this on servers.
@Mixin(targets = "tamaized.ae2jeiintegration.integration.modules.jei.categories.TransformCategory", remap = false)
public abstract class NebulaTransformCategoryMixin {
    @Inject(method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At("HEAD"), cancellable = true)
    private void eotp$nebulaSlots(IRecipeLayoutBuilder builder, RecipeHolder<TransformRecipe> holder,
                                   IFocusGroup focus, CallbackInfo ci) {
        if (NebulaTransformView.slots(builder, holder)) ci.cancel();
    }

    @Inject(method = "createRecipeExtras(Lmezz/jei/api/gui/widgets/IRecipeExtrasBuilder;Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At("HEAD"), cancellable = true)
    private void eotp$nebulaExtras(IRecipeExtrasBuilder builder, RecipeHolder<TransformRecipe> holder,
                                    IFocusGroup focus, CallbackInfo ci) {
        if (NebulaTransformView.extras(builder, holder)) ci.cancel();
    }
}
