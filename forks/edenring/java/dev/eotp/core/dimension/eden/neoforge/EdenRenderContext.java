package dev.eotp.core.dimension.eden.neoforge;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.culling.Frustum;
import org.joml.Matrix4f;

/** Native dimension-render hook inputs for the unchanged upstream rendering algorithms. */
public record EdenRenderContext(ClientLevel world,PoseStack matrixStack,Camera camera,Matrix4f positionMatrix,
                                Matrix4f projectionMatrix,float partialTick,LightTexture lightmapTextureManager,Frustum frustum) {
    public GameRenderer gameRenderer(){return Minecraft.getInstance().gameRenderer;}
    public static EdenRenderContext create(ClientLevel level,PoseStack pose,Camera camera,Matrix4f model,Matrix4f projection,float partial,LightTexture light){
        Frustum frustum=new Frustum(model,projection);var pos=camera.getPosition();frustum.prepare(pos.x,pos.y,pos.z);
        return new EdenRenderContext(level,pose,camera,new Matrix4f(model),new Matrix4f(projection),partial,light,frustum);
    }
}
