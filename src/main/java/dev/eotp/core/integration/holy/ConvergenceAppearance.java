package dev.eotp.core.integration.holy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.client.fx.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.io.DataInputStream;
import java.io.IOException;

final class ConvergenceAppearance {
    private static final String PATH="textures/effect/convergence_v8/";
    private static final float[][][] TRACKS=readTracks();

    private static float[][][] readTracks() {
        float[][][] tracks=new float[301][4][4];
        try(var stream=new DataInputStream(Minecraft.getInstance().getResourceManager().open(EOTPCore.id(PATH+"tracks.bin")))) {
            for(var sample:tracks) for(var ball:sample) for(int i=0;i<ball.length;i++) ball[i]=stream.readFloat();
        } catch(IOException error) {throw new IllegalStateException("Cannot load convergence animation",error);}
        return tracks;
    }

    private static float value(double time,int ball,int component) {
        double frame=Math.clamp(time*60,0,300);
        int i=(int)frame;
        return org.joml.Math.lerp(TRACKS[i][ball][component],TRACKS[Math.min(300,i+1)][ball][component],(float)(frame-i));
    }

    static void launch(PoseStack pose,MultiBufferSource buffers,double t,float yaw,float pitch,Vec3 origin) {
        var q=new Quaternionf().rotationY(yaw).rotateZ(pitch);
        pose.pushPose();pose.mulPose(q);
        var eye=new Sight(q.conjugate().mul(Minecraft.getInstance().gameRenderer.getMainCamera().rotation()));
        ConvergenceField.launch(new InkPass(pose,buffers,LiveInk.Family.GRAVITY,false),eye,ConvergenceAppearance::value,t);
        pose.popPose();
    }

    static void horizon(PoseStack pose,MultiBufferSource buffers,double age) {
        if(age<0||age>=5.32)return;
        var s=new Sight(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        var material=LiveInk.Family.GRAVITY;
        material.end(buffers,false);
        ConvergenceField.horizon(new InkPass(pose,buffers,material,true),s,age,true);
        material.end(buffers,true);
        ConvergenceField.horizon(new InkPass(pose,buffers,material,false),s,age,false);
    }

    private record Chip(net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state,
                        double onset,double duration,double twist) {}
    private static final java.util.Map<TrinityConvergenceEntity,java.util.List<Chip>> chips=new java.util.WeakHashMap<>();

    static void infall(TrinityConvergenceEntity cast,PoseStack pose,MultiBufferSource buffers,double time) {
        if(!cast.released() || time<3.45 || time>9.52)return;
        Vec3 center=cast.position().add(cast.impactOffset());
        var list=chips.computeIfAbsent(cast,entity->{
            var samples=new java.util.ArrayList<Chip>();
            var rng=new java.util.Random(entity.getId());
            for(int i=0;i<56;i++) {
                double a=i*2.399963,dist=.55+6.25*Math.sqrt((i+.5)/56.);
                var top=net.minecraft.core.BlockPos.containing(center.x+dist*Math.cos(a),center.y,center.z+dist*Math.sin(a));
                for(int down=0;down<4;down++) {
                    var block=top.below(down);
                    var state=cast.level().getBlockState(block);
                    if(state.isAir() || state.getRenderShape()!=net.minecraft.world.level.block.RenderShape.MODEL)continue;
                    samples.add(new Chip(block,state,ConvergenceWave.arrival(dist)+.054,.65+.48*rng.nextDouble(),rng.nextDouble()*2.6));
                    break;
                }
            }
            return samples;
        });
        for(var chip:list) {
            double u=(time-4.88-chip.onset)/chip.duration;
            if(u<=0 || u>=1 || !cast.level().getBlockState(chip.pos).isAir())continue;
            Vec3 rel=Vec3.atCenterOf(chip.pos).subtract(center);
            double angle=chip.twist*u, scale=1-u*u;
            double x=(rel.x*Math.cos(angle)-rel.z*Math.sin(angle))*scale;
            double z=(rel.x*Math.sin(angle)+rel.z*Math.cos(angle))*scale;
            double lift=Math.sin(u*Math.PI)*(.6+Math.hypot(rel.x,rel.z)*.75);
            pose.pushPose();
            var contact=cast.impactOffset();
            pose.translate(contact.x+x,contact.y+rel.y*scale+lift,contact.z+z);
            pose.mulPose(Axis.YP.rotation((float)(angle*2)));
            pose.mulPose(Axis.ZP.rotation((float)(u*4.2)));
            float size=(float)(.23*(1-u*.85));pose.scale(size,size,size);pose.translate(-.5,-.5,-.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(chip.state,pose,buffers,
                    net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
