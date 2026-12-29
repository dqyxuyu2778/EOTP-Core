package dev.eotp.core.botanical.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.eotp.core.botanical.PlatformJeiCategory;
import dev.eotp.core.botanical.PlatformRecipe;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import velrondevs.botania.api.recipe.TerrestrialAgglomerationRecipe;
import velrondevs.botania.client.integration.jei.JEIBotaniaPlugin;
import velrondevs.botania.client.integration.jei.TerrestrialAgglomerationRecipeCategory;
import velrondevs.botania.registry.BotaniaBlocks;

import java.util.List;

/** Partition the already sorted client list. The native recipe manager and other addons stay intact. */
@Mixin(value = JEIBotaniaPlugin.class, remap = false)
abstract class PlatformJeiMixin {
    @Inject(method = "registerCategories", at = @At("TAIL"))
    private void eotp$platformCategory(IRecipeCategoryRegistration registry, CallbackInfo ci) {
        registry.addRecipeCategories(new PlatformJeiCategory(registry.getJeiHelpers().getGuiHelper()));
    }

    @Inject(method = "registerRecipeCatalysts", at = @At("TAIL"))
    private void eotp$platformCatalyst(IRecipeCatalystRegistration registry, CallbackInfo ci) {
        registry.addRecipeCatalyst(new ItemStack(BotaniaBlocks.terraPlate), PlatformJeiCategory.TYPE);
    }

    @WrapOperation(method = "registerRecipes",
            slice = @Slice(from = @At(value = "FIELD", target = "Lvelrondevs/botania/client/integration/jei/TerrestrialAgglomerationRecipeCategory;TYPE:Lmezz/jei/api/recipe/RecipeType;")),
            at = @At(value = "INVOKE", target = "Lmezz/jei/api/registration/IRecipeRegistration;addRecipes(Lmezz/jei/api/recipe/RecipeType;Ljava/util/List;)V", ordinal = 0))
    private void eotp$partitionTerraPlates(IRecipeRegistration registry, RecipeType<TerrestrialAgglomerationRecipe> type,
                                            List<TerrestrialAgglomerationRecipe> recipes, Operation<Void> original) {
        if (type != TerrestrialAgglomerationRecipeCategory.TYPE) {
            original.call(registry, type, recipes);
            return;
        }
        var split = PlatformJeiCategory.split(recipes);
        original.call(registry, type, split.nativePlates());
        if (!split.custom().isEmpty()) registry.addRecipes(PlatformJeiCategory.TYPE, split.custom());
    }
}
