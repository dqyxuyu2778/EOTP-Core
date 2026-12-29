package dev.eotp.forks.betterend.mixin;

import dev.eotp.core.dimension.ForkContent;
import dev.latvian.mods.kubejs.script.data.GeneratedData;
import dev.latvian.mods.kubejs.script.data.GeneratedDataStage;
import dev.latvian.mods.kubejs.script.data.VirtualResourcePack;
import java.nio.file.Files;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = VirtualResourcePack.class, remap = false)
abstract class AuthoredResourcesMixin {
    /** Registry builders supply defaults only for paths without a hand-authored resource. */
    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void eotp$preferAuthoredResource(GeneratedData generated, CallbackInfo ci) {
        var pack = (VirtualResourcePack) (Object) this;
        var id = generated.id();
        if (pack.stage != GeneratedDataStage.INTERNAL && pack.stage != GeneratedDataStage.REGISTRIES) return;
        if (id == null || !ForkContent.owns(id)) return;
        var file = ModList.get().getModFileById(id.getNamespace()).getFile();
        if (Files.isRegularFile(file.findResource(pack.packType.getDirectory(), id.getNamespace(), id.getPath()))) {
            ci.cancel();
        }
    }
}
