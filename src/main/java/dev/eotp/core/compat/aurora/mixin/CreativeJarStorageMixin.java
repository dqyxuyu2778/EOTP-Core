package dev.eotp.core.compat.aurora.mixin;

import com.hollingsworth.arsnouveau.common.block.tile.CreativeSourceJarTile;
import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import dev.eotp.core.compat.aurora.AuroraTank;
import dev.eotp.core.compat.aurora.CreativeSourceJars;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CreativeSourceJarTile.class, remap = false)
abstract class CreativeJarStorageMixin {
    @Inject(method = "createDefaultStorage", at = @At("HEAD"), cancellable = true)
    private void eotp$typedStorage(CallbackInfoReturnable<SourceStorage> result) {
        var jar = (CreativeSourceJarTile) (Object) this;
        var kind = CreativeSourceJars.kind(jar.getBlockState());
        if (kind != null) result.setReturnValue(AuroraTank.creative(jar, kind));
    }
}
