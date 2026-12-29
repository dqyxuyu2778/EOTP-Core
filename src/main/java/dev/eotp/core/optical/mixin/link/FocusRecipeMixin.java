package dev.eotp.core.optical.mixin.link;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.eotp.core.optical.focus.FocusAttributes;
import dev.eotp.core.optical.focus.FocusInput;
import net.lpcamors.optical.recipes.FocusingRecipe;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FocusingRecipe.class, remap = false)
public abstract class FocusRecipeMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void eotp$readMode(CallbackInfo ci) {
        FocusingRecipe recipe = (FocusingRecipe) (Object) this;
        // Native 0.4.2 initializes this field to NONE even when the parameter codec read a mode.
        if (!FocusAttributes.of(recipe).isEmpty()) recipe.beamTypeCondition = recipe.getParams().condition;
    }

    @ModifyReturnValue(method = "matches(Lnet/neoforged/neoforge/items/wrapper/RecipeWrapper;Lnet/minecraft/world/level/Level;)Z",
            at = @At("RETURN"))
    private boolean eotp$checkBeam(boolean matches, RecipeWrapper input, Level level) {
        if (!matches) return false;
        FocusingRecipe recipe = (FocusingRecipe) (Object) this;
        return FocusInput.allows(input, FocusAttributes.of(recipe), recipe.getRequiredBeamType());
    }
}
