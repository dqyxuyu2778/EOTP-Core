package dev.eotp.core.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;

/** A pass belongs to one material and one uninterrupted Minecraft vertex batch. */
public final class InkPass implements InkMesh {
    private final PoseStack pose;
    private final VertexConsumer target;
    private final boolean cover;
    private int style,clock;

    public InkPass(PoseStack pose,MultiBufferSource buffers,LiveInk.Family family,boolean cover){
        this.pose=pose;this.cover=cover;target=buffers.getBuffer(family.type(cover));
    }
    private InkPass(PoseStack pose,VertexConsumer target) {
        this.pose=pose;this.target=target;this.cover=false;
    }
    public static InkPass solid(PoseStack pose,MultiBufferSource source,LiveInk.Family family) {
        return new InkPass(pose,source.getBuffer(family.solidType()));
    }
    @Override public void select(int kind,int variant,double time){
        style=(kind&255)|((variant&63)<<8)|(cover?16384:0);
        clock=(int)Math.round(time*256.)&32767;
    }
    @Override public void vertex(double x,double y,double z,double u,double v,int argb){
        target.addVertex(pose.last(),(float)x,(float)y,(float)z)
                .setColor(argb).setUv((float)u,(float)v).setUv2(style,clock);
    }
}
