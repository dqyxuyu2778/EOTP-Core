package dev.eotp.core.optical.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.eotp.core.optical.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class LensRenderer implements BlockEntityRenderer<LensMountEntity> {
    private final ItemRenderer items;
    public LensRenderer(BlockEntityRendererProvider.Context ctx) { items=ctx.getItemRenderer(); }
    public static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(OpticalContent.HOLDERS.get(),LensRenderer::new));
    }
    @Override public void render(LensMountEntity mount, float tick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        var stack = mount.lens();
        if(stack.isEmpty() || !mount.getBlockState().hasProperty(LensMount.AXIS)) return;
        pose.pushPose();
        pose.translate(.5,.5,.5);
        switch(mount.getBlockState().getValue(LensMount.AXIS)) {
            case X -> pose.mulPose(Axis.YP.rotationDegrees(90));
            case Y -> pose.mulPose(Axis.XP.rotationDegrees(90));
            default -> {}
        }
        // The built-in square filter plates have a 10 x 10 clear aperture at native scale.
        // Retain the legacy inset for external lens art with a different silhouette.
        var lens = MountedLens.read(stack);
        if (lens == null || !usesFilterPlate(lens.texture())) pose.scale(.82f,.82f,1.8f);
        items.renderStatic(stack,ItemDisplayContext.FIXED,light,overlay,pose,buffer,mount.getLevel(),0);
        pose.popPose();
    }

    private static boolean usesFilterPlate(String texture) {
        return texture.startsWith("eotp_core:item/constellation/")
                || "eotp_core:item/veil_nebula_lens".equals(texture)
                || "eotp_core:item/arcana_crystal_lens".equals(texture)
                || "eotp_core:item/mana_aluminum_lens".equals(texture)
                || "eotp_core:item/hymn_crystal_lens".equals(texture)
                || "eotp_core:item/irradiant_mana_uranium_alloy_lens".equals(texture);
    }
}
