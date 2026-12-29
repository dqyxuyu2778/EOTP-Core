package dev.eotp.core.optical.mixin.link;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.optical.client.OpticalRays;
import net.lpcamors.optical.blocks.optical_source.GenericOpticalSourceBlockEntity;
import net.lpcamors.optical.renderers.OpticalSourceRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=OpticalSourceRenderer.class,remap=false)
public abstract class SourceRenderMixin {
    @Inject(method="renderSafe(Lnet/lpcamors/optical/blocks/optical_source/GenericOpticalSourceBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",at=@At("TAIL"))
    private void eotp$bands(GenericOpticalSourceBlockEntity source, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay, CallbackInfo ci) {
        OpticalRays.source(source,pose,buffers,partialTick);
    }
}
