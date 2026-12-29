package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.client.fx.*;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.holy.GemCutEntity;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Quaternionf;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class GemCutRenderer extends EntityRenderer<GemCutEntity> {
    public GemCutRenderer(EntityRendererProvider.Context context){super(context);}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(FuriosoContent.GEM_CUT.get(),GemCutRenderer::new);
    }
    @Override public ResourceLocation getTextureLocation(GemCutEntity e){
        return EOTPCore.id("textures/entity/spell_legacy/tourmaline_triple_cut.png");
    }
    @Override public void render(GemCutEntity e,float yaw,float partial,PoseStack stack,MultiBufferSource buffers,int light){
        double t=e.frame(0)+partial*3.;
        if(t>=GemCutEntity.FRAMES)return;
        var r=new Quaternionf().rotationYXZ((float)Math.toRadians(180-e.getYRot()),(float)-Math.toRadians(e.getXRot()),0);
        stack.pushPose();stack.mulPose(r);
        var s=new Sight(r.conjugate().mul(entityRenderDispatcher.cameraOrientation()));
        LiveCuts.gem(new InkPass(stack,buffers,LiveInk.Family.BLADE,false),s,t);
        stack.popPose();
    }
}
