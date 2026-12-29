package dev.eotp.core.client;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.client.fx.LiveInk;
import static dev.eotp.core.client.fx.LiveInk.Family.FIREARM;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Matrix4f;

import java.io.IOException;

final class GatlingMuzzleFlash {
    private record Shape(float duration, float radius, float length, float sigilRadialScale, float sigilAxialScale, float[][] keys) {}
    private static Shape shape;
    static void reload(ResourceManager manager) throws IOException {
        try (var reader=manager.openAsReader(EOTPCore.id("magic_bullet/gatling_flash.json"))) {
            shape=new Gson().fromJson(reader,Shape.class);
        }
    }
    static void draw(Matrix4f muzzle, MultiBufferSource buffers, float age, long shot, float elapsed, int hold) {
        if (shape==null || age<0 || age>=hold+2) return;
        float fade=1-Math.clamp((age-hold)/2f,0f,1f);
        MagicBulletEffects.drawGatlingSigils(muzzle, buffers, elapsed, fade, shape.sigilRadialScale, shape.sigilAxialScale);
        if(age>=shape.duration) return;
        var keys=shape.keys;
        int i=0;
        while (i+2<keys.length && age>keys[i+1][0]) i++;
        var a=keys[i]; var b=keys[i+1];
        float t=(age-a[0])/(b[0]-a[0]);
        float radius=shape.radius*(a[1]+(b[1]-a[1])*t);
        float length=shape.length*(a[2]+(b[2]-a[2])*t);
        int alpha=Math.round(255*(a[3]+(b[3]-a[3])*t));
        Matrix4f m=new Matrix4f(muzzle).rotateZ((Math.floorMod(shot, 5) - 2) * .035f);
        var flame=FIREARM.draw(buffers,13,(int)shot&63,age/20.);
        for (int j=0;j<3;j++) {
            vertex(flame,m,-radius,0,0,0,0,alpha);
            vertex(flame,m,-radius,0,-length,1,0,alpha);
            vertex(flame,m,radius,0,-length,1,1,alpha);
            vertex(flame,m,radius,0,0,0,1,alpha);
            m.rotateZ((float)Math.PI/3);
        }
        Matrix4f facePose = new Matrix4f(muzzle).rotateZ((Math.floorMod(shot, 5) - 2) * .035f);
        float z=-length*.74f;
        var face=FIREARM.draw(buffers,12,(int)shot&63,age/20.);
        vertex(face,facePose,-radius,radius,z,0,0,alpha);
        vertex(face,facePose,radius,radius,z,1,0,alpha);
        vertex(face,facePose,radius,-radius,z,1,1,alpha);
        vertex(face,facePose,-radius,-radius,z,0,1,alpha);
    }
    private static void vertex(VertexConsumer vertices,Matrix4f m,float x,float y,float z,float u,float v,int alpha) {
        vertices.addVertex(m,x,y,z).setUv(u,v).setColor(255,255,255,alpha);
    }
}
