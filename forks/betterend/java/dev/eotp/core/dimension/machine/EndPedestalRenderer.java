package dev.eotp.core.dimension.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;

public final class EndPedestalRenderer implements BlockEntityRenderer<EndPedestalEntity> {
    public EndPedestalRenderer(BlockEntityRendererProvider.Context ctx) {}
    @Override public void render(EndPedestalEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var stack = be.item();
        var level = be.getLevel();
        var state = be.getBlockState();
        if (level == null || stack.isEmpty() || !EndPedestal.open(state)) return;
        var renderer = Minecraft.getInstance().getItemRenderer();
        var model = renderer.getModel(stack,level,null,0);
        var translate = model.getTransforms().ground.translation;
        float y = ((EndPedestal)state.getBlock()).center ? 1.08F : 1F;
        if (state.getValue(EndPedestal.STATE) == EndPedestal.PedestalState.PEDESTAL_TOP) y -= 0.2F;
        pose.pushPose();
        pose.translate(0.5+translate.x(),y+translate.y(),0.5+translate.z());
        float scale = stack.getItem() instanceof BlockItem ? 1.5F : 1.25F;
        pose.scale(scale,scale,scale);
        pose.mulPose(Axis.YP.rotation((level.getGameTime()%1000000+partial)/25F+6F));
        renderer.render(stack, ItemDisplayContext.GROUND,false,pose,buffers,light,overlay,model);
        pose.popPose();
    }
}
