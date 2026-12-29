package dev.eotp.core.integration.behemoth;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.client.effect.LiveLight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.world.phys.Vec3;

enum EclipseAppearance {
    MATERIAL("material orb",LiveLight.ECLIPSE_ORBS), SPIRIT("spirit orb",LiveLight.ECLIPSE_ORBS+1),
    SOUL("soul orb",LiveLight.ECLIPSE_ORBS+2), UMBRA("eclipse umbra",LiveLight.UMBRA),
    DOME("annihilation hemisphere",LiveLight.ECLIPSE_DOME);
    private final String bone;
    private final int kind;
    EclipseAppearance(String bone,int kind){this.bone=bone;this.kind=kind;}
    private static final EclipseAppearance[] ALL=values();
    static boolean sprite(String name) {
        for(var surface:ALL)if(surface.bone.equals(name))return true;
        return false;
    }
    static void draw(String name,Vec3 at,float radius,PoseStack pose,MultiBufferSource buffers,float ticks) {
        for(var surface:ALL)if(surface.bone.equals(name))surface.emit(at,radius,pose,buffers,ticks/20);
    }
    private void emit(Vec3 at,float radius,PoseStack pose,MultiBufferSource buffers,float seconds) {
        float r=radius*1.5f;
        pose.pushPose();pose.translate(at.x,at.y,at.z);
        pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        LiveLight.quad(buffers.getBuffer(LiveLight.LIGHT),pose,kind,seconds,-r,-r,r,r);
        pose.popPose();
    }
}
