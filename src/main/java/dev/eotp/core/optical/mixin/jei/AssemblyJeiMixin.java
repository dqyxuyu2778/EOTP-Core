package dev.eotp.core.optical.mixin.jei;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.compat.jei.category.SequencedAssemblyCategory;
import com.simibubi.create.content.processing.sequenced.IAssemblyRecipe;
import dev.eotp.core.optical.client.FocusText;
import net.lpcamors.optical.recipes.FocusingRecipe;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SequencedAssemblyCategory.class, remap = false)
public abstract class AssemblyJeiMixin {
    @WrapOperation(method = "getTooltipStrings(Lcom/simibubi/create/content/processing/sequenced/SequencedAssemblyRecipe;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;DD)Ljava/util/List;",
            at = @At(value = "INVOKE",
                    target = "Lcom/simibubi/create/content/processing/sequenced/IAssemblyRecipe;getDescriptionForAssembly()Lnet/minecraft/network/chat/Component;"))
    private Component eotp$stepDescription(IAssemblyRecipe current, Operation<Component> original) {
        Component description = original.call(current);
        return current instanceof FocusingRecipe focus ? FocusText.step(focus, description) : description;
    }
}
