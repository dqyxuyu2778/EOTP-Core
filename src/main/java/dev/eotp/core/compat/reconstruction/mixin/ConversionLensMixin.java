package dev.eotp.core.compat.reconstruction.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import de.ellpeck.actuallyadditions.api.internal.IAtomicReconstructor;
import de.ellpeck.actuallyadditions.mod.crafting.LaserRecipe;
import dev.eotp.core.compat.reconstruction.ReconstructionChamber;
import dev.eotp.core.compat.reconstruction.ReconstructionChamberEntity;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * AA 1.3.26 has no per-block conversion event. Adapt only the first laser lookup,
 * a block in AA's native transverse plane. The item-entity lookup remains untouched.
 */
@Pseudo
@Mixin(targets = "de.ellpeck.actuallyadditions.mod.misc.apiimpl.MethodHandler", remap = false)
abstract class ConversionLensMixin {
    @WrapOperation(method = "invokeConversionLens", require = 1, allow = 1,
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lde/ellpeck/actuallyadditions/mod/crafting/LaserRecipe;getRecipeForStack(Lnet/minecraft/world/item/ItemStack;)Ljava/util/Optional;"))
    private Optional<RecipeHolder<LaserRecipe>> eotp$visitChamber(
            ItemStack candidate, Operation<Optional<RecipeHolder<LaserRecipe>>> original,
            @Local(argsOnly = true) IAtomicReconstructor emitter,
            @Local(ordinal = 1) BlockPos scannedPos) {
        if (!(candidate.getItem() instanceof BlockItem item)
                || !(item.getBlock() instanceof ReconstructionChamber)) {
            return original.call(candidate);
        }
        if (emitter.getWorldObject() instanceof ServerLevel level && level.getChunkSource().getChunkNow(scannedPos.getX() >> 4, scannedPos.getZ() >> 4) != null
                && level.getBlockEntity(scannedPos) instanceof ReconstructionChamberEntity chamber) {
            chamber.onLaser(emitter);
        }
        // The casing itself must never become a world-conversion ingredient.
        return Optional.empty();
    }
}
