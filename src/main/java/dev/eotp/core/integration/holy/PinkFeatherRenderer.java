package dev.eotp.core.integration.holy;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.client.fx.*;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.voidschool.FuriosoContent;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Quaternionf;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class PinkFeatherRenderer extends EntityRenderer<PinkFeatherFlight> {
    public PinkFeatherRenderer(EntityRendererProvider.Context context){super(context);}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(FuriosoContent.PINK_FEATHER.get(),PinkFeatherRenderer::new);
    }
    @Override public ResourceLocation getTextureLocation(PinkFeatherFlight e){
        return EOTPCore.id("textures/entity/spell_legacy/pink_feather_missile.png");
    }
    @Override public void render(PinkFeatherFlight e,float yaw,float partial,PoseStack stack,MultiBufferSource buffers,int light){
        double frame=e.frame(0)+3.*partial;
        if(frame>=PinkFeatherFlight.FRAMES)return;
        Quaternionf r=new Quaternionf().rotationYXZ((float)-Math.toRadians(e.getYRot()),(float)Math.toRadians(e.getXRot()),0);
        stack.pushPose();
        stack.mulPose(r);
        Sight view=new Sight(r.conjugate().mul(entityRenderDispatcher.cameraOrientation()));
        InkMesh o=new InkPass(stack,buffers,LiveInk.Family.SOUL,false);
        if(e.impact())SpiritFlight.hit(o,view,frame-PinkFeatherFlight.IMPACT_FRAME);
        else SpiritFlight.draw(o,view,e::limit,frame);
        stack.popPose();
    }
}
