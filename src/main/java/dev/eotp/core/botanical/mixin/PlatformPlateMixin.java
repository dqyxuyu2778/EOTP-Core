package dev.eotp.core.botanical.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.eotp.core.botanical.PlatformRecipe;
import dev.eotp.core.botanical.PlateTint;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import velrondevs.botania.api.recipe.ContainerRecipeInput;
import velrondevs.botania.api.recipe.TerrestrialAgglomerationRecipe;
import velrondevs.botania.common.block.block_entity.TerrestrialAgglomerationPlateBlockEntity;
import velrondevs.botania.registry.BotaniaRecipeTypes;

@Mixin(value = TerrestrialAgglomerationPlateBlockEntity.class, remap = false)
abstract class PlatformPlateMixin implements PlateTint {
    @Shadow private List<ItemEntity> getItemEntities() { throw new AssertionError(); }
    @Shadow private SimpleContainer getInventory(List<ItemEntity> entities) { throw new AssertionError(); }
    @Unique private int eotp$colorStart = -1, eotp$colorEnd = -1;

    @Unique private RecipeHolder<TerrestrialAgglomerationRecipe> eotp$find(SimpleContainer items) {
        var plate = (TerrestrialAgglomerationPlateBlockEntity)(Object)this;
        var level = plate.getLevel();
        if (level == null || items.isEmpty()) return null;
        var input = new ContainerRecipeInput(items);
        for (var holder : level.getRecipeManager().getAllRecipesFor(BotaniaRecipeTypes.TERRA_PLATE_TYPE))
            if (holder.value() instanceof PlatformRecipe custom && custom.matchesAt(input, level, plate.getBlockPos()))
                return holder;
        return null;
    }

    // Permit a non-standard pad only for that specific ingredient combination.
    @Inject(method = "hasValidPlatform", at = @At("RETURN"), cancellable = true)
    private void eotp$platform(CallbackInfoReturnable<Boolean> ci) {
        if (ci.getReturnValueZ()) return;
        Level level = ((TerrestrialAgglomerationPlateBlockEntity)(Object)this).getLevel();
        if (level == null) return;
        for (var h : level.getRecipeManager().getAllRecipesFor(BotaniaRecipeTypes.TERRA_PLATE_TYPE)) {
            if (!(h.value() instanceof PlatformRecipe)) continue;
            if (eotp$find(getInventory(getItemEntities())) != null) ci.setReturnValue(true);
            break;
        }
    }

    @Inject(method = "getCurrentRecipeHolder", at = @At("HEAD"), cancellable = true)
    private void eotp$resolve(SimpleContainer items, CallbackInfoReturnable<RecipeHolder<TerrestrialAgglomerationRecipe>> ci) {
        var selected = eotp$find(items);
        if (selected != null) ci.setReturnValue(selected);
    }

    // Only touch the platform once Botania itself has successfully placed the result into the world.
    @ModifyExpressionValue(method = "serverTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean eotp$afterCraft(boolean spawned, Level level, BlockPos pos, BlockState state,
            TerrestrialAgglomerationPlateBlockEntity self, @Local TerrestrialAgglomerationRecipe recipe) {
        if (spawned && recipe instanceof PlatformRecipe custom) custom.finish(level, pos);
        return spawned;
    }

    @ModifyExpressionValue(method = "serverTick", at = @At(value = "INVOKE",
            target = "Lvelrondevs/botania/common/block/block_entity/TerrestrialAgglomerationPlateBlockEntity;getCurrentRecipeHolder(Lnet/minecraft/world/SimpleContainer;)Lnet/minecraft/world/item/crafting/RecipeHolder;"))
    private static RecipeHolder<TerrestrialAgglomerationRecipe> eotp$selectColors(
            RecipeHolder<TerrestrialAgglomerationRecipe> recipe, Level level, BlockPos pos, BlockState state,
            TerrestrialAgglomerationPlateBlockEntity self) {
        var tint = (PlateTint)(Object)self;
        if (recipe != null && recipe.value() instanceof PlatformRecipe custom)
            tint.eotp$tint(custom.rules().color1(), custom.rules().color2());
        else tint.eotp$tint(-1,-1);
        return recipe;
    }
    @Override public void eotp$tint(int start, int end) { eotp$colorStart = start; eotp$colorEnd = end; }
    @Override public int eotp$start() { return eotp$colorStart; }
    @Override public int eotp$end() { return eotp$colorEnd; }

    // TERRA_PLATE has exactly one network argument. Keep it unchanged and sync the two RGB values with mana.
    @Inject(method = "writePacketNBT", at = @At("TAIL"))
    private void eotp$writeColors(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (eotp$colorStart < 0) return;
        tag.putInt("EotpTintStart", eotp$colorStart);
        tag.putInt("EotpTintEnd", eotp$colorEnd);
    }
    @Inject(method = "readPacketNBT", at = @At("TAIL"))
    private void eotp$readColors(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (tag.contains("EotpTintStart")) eotp$tint(tag.getInt("EotpTintStart"),tag.getInt("EotpTintEnd"));
        else eotp$tint(-1,-1);
    }
}
