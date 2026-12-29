package dev.eotp.core.optical.client;

import com.mojang.blaze3d.vertex.*;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.optical.BeamView;
import java.util.List;
import net.lpcamors.optical.blocks.optical_source.GenericOpticalSourceBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.*;

public final class OpticalRays {
    private static final RenderType LIGHT=RenderType.entityTranslucentEmissive(EOTPCore.id("textures/block/optical_ray.png"));
    private OpticalRays() {}

    public static void source(GenericOpticalSourceBlockEntity be, PoseStack pose, MultiBufferSource buffers,float partial) {
        if (be.sections.isEmpty() || !be.isActive() || be.getLevel()==null) return;
        float clock=clock(be.getLevel().getGameTime(),partial);
        for (var section:be.sections) {
            if (section.beamProperties().signal().isEmpty()) continue;
            BeamView v=BeamView.of(section);
            if (v!=null && v.enhanced()) render(v,be.getBlockPos(),pose,buffers,clock,!be.shouldRenderBeam());
        }
    }
    public static void tunnel(List<BeamView> views,BlockPos origin,PoseStack pose,MultiBufferSource buffers,float partial) {
        var level=Minecraft.getInstance().level;
        if (level==null) return;
        float clock=clock(level.getGameTime(),partial);
        for(var view:views) render(view,origin,pose,buffers,clock,true);
    }
    private static float clock(long t,float pt) { return (t%720000L)+pt; }
    private static void render(BeamView beam,BlockPos origin,PoseStack pose,MultiBufferSource buffers,float clock,boolean core) {
        var from=beam.from();
        var to=beam.to();
        int dx=to.getX()-from.getX(),dy=to.getY()-from.getY(),dz=to.getZ()-from.getZ();
        int len=Math.abs(dx)+Math.abs(dy)+Math.abs(dz);
        if(len==0 || len>128) return;
        Direction axis=Direction.getNearest(dx,dy,dz);
        pose.pushPose();
        pose.translate(from.getX()-origin.getX()+.5,from.getY()-origin.getY()+.5,from.getZ()-origin.getZ()+.5);
        pose.mulPose(axis.getRotation());
        var mat=pose.last();
        var out=buffers.getBuffer(LIGHT);
        BeamGeometry.Sink sink=(x,y,z,argb) -> out.addVertex(mat,x,y,z).setColor(argb).setUv(.5f,.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(mat,0,1,0);
        BeamGeometry.draw(sink,len,clock,core,beam.color(),beam.first(),beam.second(),beam.third(),beam.arcana());
        if (beam.alloy()) BeamGeometry.alloy(sink,len,clock,beam.irradiant(),beam.mana(),beam.triple());
        if (beam.stars()!=0) StellarBeams.draw(sink,len,clock,beam.stars());
        if (beam.aluminum()) BeamGeometry.aluminum(sink,len,clock);
        if (beam.veil()) VeilFilaments.draw(sink,len,clock,beam.first() >= 0 || beam.alloy() || beam.stars() != 0);
        pose.popPose();
    }
}
