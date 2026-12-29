package dev.eotp.core.integration.ae2.nebula.mixin;

import appeng.recipes.transform.TransformCircumstance;
import appeng.recipes.transform.TransformLogic;
import appeng.recipes.transform.TransformRecipe;
import com.llamalad7.mixinextras.sugar.Local;
import dev.eotp.core.integration.ae2.NebulaBlast;
import java.util.function.Predicate;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TransformLogic.class, remap = false)
abstract class NebulaTransformMixin implements NebulaBlast.Hook {
    // AE2 19.2.19 constructs its consumed-stack list only after missingIngredients.isEmpty().
    // Use the hit entity, so a nearby identical stack cannot absorb a second explosion callback.
    @Inject(method = "tryTransform", at = @At(value = "NEW", target = "java/util/ArrayList"),
            cancellable = true, require = 1, allow = 1)
    private static void eotp$nebulaBlast(ItemEntity source, Predicate<TransformCircumstance> circumstance,
            CallbackInfoReturnable<Boolean> cir, @Local RecipeHolder<TransformRecipe> holder) {
        if (!NebulaBlast.matches(holder)) return;
        NebulaBlast.convert(source);
        // Even on veto, AE2 must cancel explosion damage to the restored input and skip its single output.
        cir.setReturnValue(true);
    }
}
