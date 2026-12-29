package dev.eotp.core.optical.mixin.jei;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import dev.eotp.core.optical.client.FocusText;
import java.util.List;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import net.lpcamors.optical.recipes.FocusingRecipe;
import net.lpcamors.optical.recipes.FocusingRecipeCategory;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FocusingRecipeCategory.class, remap = false)
public abstract class FocusJeiMixin extends CreateRecipeCategory<FocusingRecipe> {
    protected FocusJeiMixin(Info<FocusingRecipe> info) { super(info); }

    @WrapOperation(method = "renderWidgets", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I"))
    private int eotp$band(GuiGraphics graphics, Font font, Component band, int x, int y, int color,
                          boolean shadow, Operation<Integer> original, @Local(argsOnly = true) FocusingRecipe recipe,
                          @Local(argsOnly = true, ordinal = 0) double mx,
                          @Local(argsOnly = true, ordinal = 1) double my) {
        int end = original.call(graphics, font, band, x, y, color, shadow);
        FocusText.drawLabel(graphics, font, recipe, end, y, mx, my);
        return end;
    }

    @Override
    public List<Component> getTooltipStrings(RecipeHolder<FocusingRecipe> recipe, IRecipeSlotsView slots, double x, double y) {
        return FocusText.hover(recipe.value(), x, y, super.getTooltipStrings(recipe, slots, x, y));
    }
}
