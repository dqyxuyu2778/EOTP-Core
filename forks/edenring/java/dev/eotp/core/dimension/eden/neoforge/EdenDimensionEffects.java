package dev.eotp.core.dimension.eden.neoforge;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import org.joml.Matrix4f;
import dev.eotp.core.dimension.eden.client.environment.renderers.*;

public final class EdenDimensionEffects extends DimensionSpecialEffects.OverworldEffects {
    private final EdenSkyRenderer sky=new EdenSkyRenderer();
    private final EdenCloudRenderer clouds=new EdenCloudRenderer();
    private final EdenWeatherRenderer weather=new EdenWeatherRenderer();
    private Matrix4f view=new Matrix4f(),projection=new Matrix4f();
    @Override public boolean renderSky(ClientLevel level,int ticks,float partial,Matrix4f model,Camera camera,Matrix4f projection,boolean foggy,Runnable setupFog){
        this.view.set(model);this.projection.set(projection);setupFog.run();
        PoseStack pose=new PoseStack();pose.mulPose(model);
        sky.render(EdenRenderContext.create(level,pose,camera,model,projection,partial,Minecraft.getInstance().gameRenderer.lightTexture()));return true;
    }
    @Override public boolean renderClouds(ClientLevel level,int ticks,float partial,PoseStack pose,double x,double y,double z,Matrix4f model,Matrix4f projection){
        this.view.set(model);this.projection.set(projection);
        clouds.render(EdenRenderContext.create(level,pose,Minecraft.getInstance().gameRenderer.getMainCamera(),model,projection,partial,Minecraft.getInstance().gameRenderer.lightTexture()));return true;
    }
    @Override public boolean renderSnowAndRain(ClientLevel level,int ticks,float partial,LightTexture light,double x,double y,double z){
        PoseStack pose=new PoseStack();pose.mulPose(view);
        weather.render(EdenRenderContext.create(level,pose,Minecraft.getInstance().gameRenderer.getMainCamera(),view,projection,partial,light));return true;
    }
}
