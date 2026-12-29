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
public final class MaterialSlashRenderer extends EntityRenderer<MaterialSlash> {
    public MaterialSlashRenderer(EntityRendererProvider.Context context){super(context);}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(FuriosoContent.MATERIAL_SLASH.get(),MaterialSlashRenderer::new);
    }
    @Override public ResourceLocation getTextureLocation(MaterialSlash e){
        return EOTPCore.id("textures/entity/spell_legacy/trinity_material.png");
    }
    @Override public void render(MaterialSlash e,float yaw,float partial,PoseStack stack,MultiBufferSource buffers,int light){
        double t=e.frame(partial);
        if(t<0||t>=(e.contact()?17:MaterialSlash.BLADE.frames))return;
        var r=new Quaternionf().rotationYXZ((float)-Math.toRadians(e.getYRot()),(float)Math.toRadians(e.getXRot()),0);
        stack.pushPose();stack.mulPose(r);
        var s=new Sight(r.conjugate().mul(entityRenderDispatcher.cameraOrientation()));
        var o=new InkPass(stack,buffers,LiveInk.Family.BLADE,false);
        if(e.contact())LiveCuts.contact(o,s,t);
        else LiveCuts.material(o,s,MaterialSlash.BLADE::sample,t);
        stack.popPose();
    }
}
