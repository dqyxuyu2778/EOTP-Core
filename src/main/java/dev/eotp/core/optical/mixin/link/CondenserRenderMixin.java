package dev.eotp.core.optical.mixin.link;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.optical.client.OpticalRays;
import net.lpcamors.optical.blocks.beam_condenser.BeamCondenserBlockEntity;
import net.lpcamors.optical.renderers.BeamCondenserRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=BeamCondenserRenderer.class,remap=false)
public abstract class CondenserRenderMixin {
    @Inject(method="renderSafe(Lnet/lpcamors/optical/blocks/beam_condenser/BeamCondenserBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",at=@At("TAIL"))
    private void eotp$bands(BeamCondenserBlockEntity source, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay, CallbackInfo ci) {
        OpticalRays.source(source,pose,buffers,partialTick);
    }
}
