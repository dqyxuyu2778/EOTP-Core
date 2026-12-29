package dev.eotp.core.optical.mixin.link;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import dev.eotp.core.optical.focus.FocusAttributes;
import dev.eotp.core.optical.focus.FocusInput;
import dev.eotp.core.optical.focus.FocusSelection;
import java.util.Optional;
import net.lpcamors.optical.blocks.beam_focuser.BeamFocuserHelper;
import net.lpcamors.optical.recipes.FocusingRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BeamFocuserHelper.class, remap = false)
public abstract class FocusLookupMixin {
    @WrapOperation(method = "getFocusingRecipe", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/processing/sequenced/SequencedAssemblyRecipe;getRecipe(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/crafting/RecipeType;Ljava/lang/Class;)Ljava/util/Optional;"))
    private static Optional<RecipeHolder<FocusingRecipe>> eotp$sequence(
            Level level, ItemStack stack, RecipeType<FocusingRecipe> type, Class<FocusingRecipe> kind,
            Operation<Optional<RecipeHolder<FocusingRecipe>>> original, @Local(argsOnly = true) RecipeWrapper input,
            @Cancellable CallbackInfoReturnable<Optional<RecipeHolder<FocusingRecipe>>> result) {
        if (!FocusInput.hasAttributes(input)) {
            var first = original.call(level, stack, type, kind);
            if (first.isEmpty() || FocusAttributes.of(first.get().value()).isEmpty()) return first;
        }
        // This native overload preserves the current assembly id, step, loops and advance() result.
        var steps = SequencedAssemblyRecipe.getRecipes(level, stack, type, kind, ignored -> true);
        if (steps.isEmpty()) return Optional.empty();
        var matched = FocusSelection.best(steps, input, level, true);
        // A rejected assembly step cannot fall through to a plain recipe or an automatic profile.
        if (matched.isEmpty()) result.setReturnValue(Optional.empty());
        return matched;
    }

    @WrapOperation(method = "getFocusingRecipe", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"))
    private static Optional<RecipeHolder<FocusingRecipe>> eotp$ordinary(
            RecipeManager manager, RecipeType<FocusingRecipe> type, RecipeInput input, Level level,
            Operation<Optional<RecipeHolder<FocusingRecipe>>> original) {
        if (input instanceof RecipeWrapper slots && FocusInput.hasAttributes(slots))
            return FocusSelection.best(manager.getAllRecipesFor(type), slots, level, false);
        return original.call(manager, type, input, level);
    }
}
