package dev.eotp.core.compat.aurora.mixin;

import org.spongepowered.asm.mixin.Pseudo;
import com.llamalad7.mixinextras.sugar.Local;
import dev.eotp.core.compat.aurora.SteamImbuement;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(targets = "com.hollingsworth.arsnouveau.client.jei.ImbuementRecipeCategory", remap = false)
abstract class SteamImbuementJeiMixin {
    @ModifyConstant(method = "draw(Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;Lnet/minecraft/client/gui/GuiGraphics;DD)V",
            constant = @Constant(stringValue = "ars_nouveau.source"), require = 1)
    private String eotp$sourceLabel(String key, @Local(argsOnly = true) RecipeHolder<?> recipe) {
        return SteamImbuement.GRAPHITE.equals(recipe.id()) ? "jei.eotp_core.steam_imbuement" : key;
    }
}
