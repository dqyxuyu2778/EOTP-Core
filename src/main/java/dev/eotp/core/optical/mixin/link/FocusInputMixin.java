package dev.eotp.core.optical.mixin.link;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.eotp.core.optical.LensBeam;
import dev.eotp.core.optical.focus.FocusAttributes;
import dev.eotp.core.optical.focus.FocusInput;
import java.util.Optional;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamProperties;
import net.lpcamors.optical.recipes.FocusingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.lpcamors.optical.blocks.beam_focuser.BeamFocuserBlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = BeamFocuserBlockEntity.class, remap = false)
public abstract class FocusInputMixin {
    @Shadow public int processingTicks;
    @Unique private FocusingRecipe eotp$running;

    // The original inventory still supplies the item and filter at entry and before rollResults().
    @Redirect(method = "getWrapperFor", at = @At(value = "NEW",
            target = "(Lnet/neoforged/neoforge/items/IItemHandler;)Lnet/neoforged/neoforge/items/wrapper/RecipeWrapper;"))
    private RecipeWrapper eotp$input(IItemHandler inventory) {
        var machine = (BeamFocuserBlockEntity) (Object) this;
        return new FocusInput(inventory, machine.getOptionalBeamProperties().orElse(null));
    }

    // Optical checks at start and again at processingTicks == 5, just before it consumes the item.
    // If swapping lenses selects another recipe, that recipe must run its own full duration.
    @ModifyExpressionValue(method = "whenItemHeld", at = @At(value = "INVOKE",
            target = "Lnet/lpcamors/optical/blocks/beam_focuser/BeamFocuserHelper;getFocusingRecipe(Lnet/minecraft/world/level/Level;Lnet/neoforged/neoforge/items/wrapper/RecipeWrapper;Lnet/lpcamors/optical/blocks/optical_source/BeamHelper$BeamType;)Ljava/util/Optional;"))
    private Optional<RecipeHolder<FocusingRecipe>> eotp$timeSelectedRecipe(Optional<RecipeHolder<FocusingRecipe>> chosen) {
        FocusingRecipe next = chosen.isPresent() ? chosen.get().value() : null;
        if (next != null && FocusAttributes.of(next).isEmpty()) next = null;
        if (processingTicks == 5 && eotp$running != next) processingTicks = -1;
        eotp$running = processingTicks == -1 ? next : null;
        return chosen;
    }

    @Inject(method = "receiveBeam", at = @At("HEAD"))
    private void eotp$checkChangedBeam(BeamProperties beam, boolean onUpdate, CallbackInfo ci) {
        if (!onUpdate || eotp$running == null || processingTicks < 5) return;
        if (!eotp$running.getRequiredBeamType().test(beam.beamType())
                || !LensBeam.attributes(beam).containsAll(FocusAttributes.of(eotp$running))) {
            processingTicks = -1;
            eotp$running = null;
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void eotp$forgetCompletedJob(CallbackInfo ci) {
        if (processingTicks < 5) eotp$running = null;
    }
}
