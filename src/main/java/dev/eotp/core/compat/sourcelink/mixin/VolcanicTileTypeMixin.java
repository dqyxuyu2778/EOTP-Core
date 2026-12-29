package dev.eotp.core.compat.sourcelink.mixin;

import com.hollingsworth.arsnouveau.common.block.tile.VolcanicSourcelinkTile;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.eotp.core.compat.sourcelink.AmbrosiumSourcelink;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = VolcanicSourcelinkTile.class, remap = false)
abstract class VolcanicTileTypeMixin {
    // Ars 5.13.3 hardcodes VOLCANIC_TILE before calling its typed SourcelinkTile constructor.
    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/hollingsworth/arsnouveau/setup/registry/BlockEntityTypeRegistryWrapper;get()Ljava/lang/Object;"),
            require = 1)
    private static Object eotp$selectSourcelinkType(Object original, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof AmbrosiumSourcelink ? AmbrosiumSourcelink.tileType() : original;
    }
}
