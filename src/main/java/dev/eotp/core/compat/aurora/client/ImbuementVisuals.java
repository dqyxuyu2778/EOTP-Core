package dev.eotp.core.compat.aurora.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.BubbleSourcelink;
import dev.eotp.core.compat.aurora.FluidImbuement;
import net.createmod.catnip.render.FluidRenderHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.fluids.FluidStack;

/** Dynamic parts only. The shell is baked into the chunk, the inventory model includes both. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
public final class ImbuementVisuals {
    private static final ModelResourceLocation ROTOR = part("fluid_imbuement_chamber_rotor");
    private static final ModelResourceLocation PEARL = part("bubble_sourcelink_pearl");
    private static final FluidRenderHelper<FluidStack> FLUID = new FluidRenderHelper<>();
    private static ModelResourceLocation part(String name) {
        return ModelResourceLocation.standalone(EOTPCore.id("block/"+name));
    }
    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional event) {
        event.register(ROTOR);
        event.register(PEARL);
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(FluidImbuement.TYPE.get(),ctx -> ImbuementVisuals::chamber);
        event.registerBlockEntityRenderer(BubbleSourcelink.TYPE.get(),ctx -> ImbuementVisuals::sourcelink);
    }
    private static void model(ModelResourceLocation key, PoseStack pose, MultiBufferSource buffers, int light) {
        var mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
                null,mc.getModelManager().getModel(key),1,1,1,light,OverlayTexture.NO_OVERLAY);
    }
    private static void fluid(FluidStack stack,float r,float low,float high,PoseStack pose,MultiBufferSource buffers,int light) {
        if (stack.isEmpty() || high-low<0.01f) return;
        FLUID.renderFluidBox(stack, .5f-r/16,low/16,.5f-r/16,.5f+r/16,high/16,.5f+r/16,buffers,pose,light,true,false);
    }
    private static void chamber(FluidImbuement.Tile tile, float partial, PoseStack pose, MultiBufferSource buffers,
                                int light, int overlay) {
        float progress=tile.progress(partial), angle=-Mth.TWO_PI*2*progress;
        pose.pushPose();
        pose.translate(.5,.23*Mth.cos(angle)/16,.5);
        pose.mulPose(Axis.YP.rotation(angle));
        pose.translate(-.5,0,-.5);
        model(ROTOR,pose,buffers,light);
        pose.popPose();
        var input=tile.startFluid();
        var result=tile.targetFluid();
        float surface=4.31f+5.29f*Mth.lerp(progress,input.getAmount(),result.getAmount())/1000f;
        float front=Mth.lerp(progress,4.31f,surface);
        fluid(result,2.87f,4.31f,front,pose,buffers,LightTexture.FULL_BRIGHT);
        fluid(input,2.87f,front+.005f,surface,pose,buffers,light);
        if (tile.running()) sparks(progress*5,pose,buffers,false);
    }
    private static void sourcelink(BubbleSourcelink.Tile tile, float partial, PoseStack pose, MultiBufferSource buffers,
                                   int light, int overlay) {
        if (tile.getLevel()==null) return;
        float seconds=(tile.getLevel().getGameTime()%2000+partial)/20f;
        fluid(tile.liquid(),3.29f,9.63f,9.63f+3.29f*tile.liquid().getAmount()/1000f,pose,buffers,light);
        pose.pushPose();
        pose.translate(0,.44*Mth.sin(Mth.PI*seconds)/16,0);
        model(PEARL,pose,buffers,LightTexture.FULL_BRIGHT);
        pose.popPose();
        if (tile.active()) sparks(seconds,pose,buffers,true);
    }
    // Emit the same spiral on every client, without spawning persistent particle objects or sending packets.
    private static void sparks(float t, PoseStack pose, MultiBufferSource buffers, boolean bubbles) {
        var vertices=buffers.getBuffer(RenderType.lightning());
        var rotation=Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        for(int i=0;i<(bubbles?10:15);i++) {
            float f=(bubbles?t*.64f+i*.32f:t*.51f+i/15f)%1;
            float a=bubbles?t*2.4f+i*2.17f:f*5+i*2.12f+t*3.2f;
            float r=(bubbles?4.8f-2.65f*f:7.5f-4*f)/16;
            float s=(bubbles?.16f+.22f*(i%2):i%4==0?.38f:.13f)*Mth.sin(f*Mth.PI)/16;
            int rgb=bubbles?0xffcae8:i%2==0?0x93e8ff:0xf9a6ff;
            pose.pushPose();
            pose.translate(.5f+r*Mth.cos(a),(bubbles?10.4f+10.3f*f:2.4f+10*f)/16,.5f+r*Mth.sin(a));
            pose.mulPose(rotation);
            int color=rgb | (bubbles?0xe9000000:0xdc000000);
            var mat=pose.last().pose();
            vertices.addVertex(mat,-s,0,0).setColor(color);
            vertices.addVertex(mat,0,-s,0).setColor(color);
            vertices.addVertex(mat,s,0,0).setColor(color);
            vertices.addVertex(mat,0,s,0).setColor(color);
            pose.popPose();
        }
    }
}
