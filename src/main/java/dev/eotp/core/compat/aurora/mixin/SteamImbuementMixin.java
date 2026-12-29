package dev.eotp.core.compat.aurora.mixin;

import com.hollingsworth.arsnouveau.api.imbuement_chamber.IImbuementRecipe;
import com.hollingsworth.arsnouveau.common.block.tile.ImbuementTile;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import dev.eotp.core.compat.aurora.SteamImbuement;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ImbuementTile.class, remap = false)
abstract class SteamImbuementMixin {
    @Shadow int craftTicks;

    // The ordinary chamber can supply itself with 10 source when no jar is found.
    // Stop before that branch. Leave its own validation, 100-tick timer, assembly,
    // item insertion, particles and container updates intact.
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lcom/hollingsworth/arsnouveau/api/imbuement_chamber/IImbuementRecipe;getSourceCost(Lcom/hollingsworth/arsnouveau/common/block/tile/ImbuementTile;)I"), require = 1)
    private int eotp$steamCharge(IImbuementRecipe recipe, ImbuementTile chamber,
                                  Operation<Integer> original, @Cancellable CallbackInfo tick) {
        int price = original.call(recipe, chamber);
        if (!SteamImbuement.applies(chamber, recipe)) return price;
        if (craftTicks > 0 || !(chamber.getLevel() instanceof ServerLevel level)
                || level.getGameTime() % 20 != 0
                || !SteamImbuement.pay(level, chamber.getBlockPos(), price)) {
            tick.cancel();
        }
        // Already paid in steam (or waiting). No second debit from ordinary source.
        return 0;
    }

    @WrapOperation(method = "getTooltip", at = @At(value = "INVOKE",
            target = "Lcom/hollingsworth/arsnouveau/api/imbuement_chamber/IImbuementRecipe;getCraftingProgressText(Lcom/hollingsworth/arsnouveau/common/block/tile/ImbuementTile;I)Lnet/minecraft/network/chat/Component;"), require = 1)
    private Component eotp$steamTooltip(IImbuementRecipe recipe, ImbuementTile chamber, int percent,
                                         Operation<Component> original) {
        if (!SteamImbuement.applies(chamber, recipe)) return original.call(recipe, chamber, percent);
        return Component.translatable("jei.eotp_core.steam_imbuement", recipe.getSourceCost(chamber));
    }
}
