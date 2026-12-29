package dev.eotp.core.integration.fieryiron;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class FractureVisuals {
    private static final RenderType SEAL=RenderType.entityTranslucentEmissive(
            ResourceLocation.fromNamespaceAndPath("cataclysm","textures/entity/flame_strike_sigil.png"));
    static void draw(FieryIronIgnis boss,float partial,PoseStack pose,MultiBufferSource buffers) {
        float t=boss.barrageAge(partial);
        if(t<0 || t>=ArenaBarrage.DURATION) return;
        Vec3 delta=boss.barrageOrigin().subtract(boss.getPosition(partial));
        pose.pushPose();
        pose.translate(delta.x,delta.y,delta.z);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(t*.32f));
        float alpha=Mth.clamp(t/7,0,1)*Mth.clamp((169-t)/14,0,1);
        double radius=4.88*(.82+.18*Mth.clamp(t/9,0,1));
        VertexConsumer seal=buffers.getBuffer(SEAL);
        for(int i=0;i<4;i++) {
            int u=(i==1 || i==2)?1:0, w=i>=2?1:0;
            seal.addVertex(pose.last(),(float)((2*u-1)*radius),.025f,(float)((2*w-1)*radius))
                    .setColor(255,255,255,(int)(255*alpha)).setUv(u,w).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(),0,1,0);
        }
        pose.popPose();
        pose.popPose();
        if(!EmberPass.fallback())return;
        pose.pushPose();pose.translate(delta.x,delta.y,delta.z);
        var list=ArenaBarrage.BY_TICK.get((int)t);
        Vec3 eye=net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(boss.barrageOrigin());
        for(var cut:list){
            float age=t-cut.start();
            OdachiVisuals.straight(pose,buffers,cut.point(0),cut.point(1),eye,4.95*cut.width(),age,cut.life());
        }
        pose.popPose();

    }

}
