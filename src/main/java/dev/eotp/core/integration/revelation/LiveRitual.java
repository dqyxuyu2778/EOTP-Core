package dev.eotp.core.integration.revelation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.eotp.core.client.fx.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

public final class LiveRitual {
    static final int[] END={256,246,427};
    public record CameraPose(Vec3 eye,float yaw,float pitch,float roll){}
    record Shot(int tier,Vec3 altar,float frame,boolean director,long start){}
    static Shot sample(float partial){
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null)return null;
        var data=mc.player.getPersistentData();
        if(!data.contains(RitualStart.KEY))return null;
        var tag=data.getCompound(RitualStart.KEY);
        int tier=tag.getInt("tier");
        if(tier<0||tier>2)return null;
        var center=Vec3.atBottomCenterOf(BlockPos.of(tag.getLong("position"))).add(0,1.023,0);
        return new Shot(tier,center,(mc.level.getGameTime()-tag.getLong("start")+partial)*1.5f,
            tag.getBoolean("cinematic") && RevelationClient.directing(),tag.getLong("start"));
    }
    static float ease(double t){float a=(float)Mth.clamp(t,0,1);return a*a*(3-2*a);}
    static double sunHeight(float frame){return Ceremony.sun(frame);}
    private static java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientLevel> measuredLevel=new java.lang.ref.WeakReference<>(null);
    private static Vec3 measuredAltar;
    private static long measuredStart;
    private static double clearHeight;
    // Read only chunks already held by the client. Above their highest section, an upward
    // frustum contains sky even when the altar was built below another Aether island.
    static double heightForDeparture(Shot shot){
        var mc=Minecraft.getInstance();
        if(mc.level!=measuredLevel.get() || !shot.altar.equals(measuredAltar) || shot.start!=measuredStart){
            measuredLevel=new java.lang.ref.WeakReference<>(mc.level);measuredStart=shot.start;measuredAltar=shot.altar;clearHeight=shot.altar.y+9;
            int cx=Mth.floor(shot.altar.x)>>4,cz=Mth.floor(shot.altar.z)>>4,r=mc.options.getEffectiveRenderDistance()+2;
            for(int x=cx-r;x<=cx+r;x++)for(int z=cz-r;z<=cz+r;z++){
                var chunk=mc.level.getChunkSource().getChunk(x,z,net.minecraft.world.level.chunk.status.ChunkStatus.FULL,false);
                if(chunk!=null)clearHeight=Math.max(clearHeight,chunk.getHighestSectionPosition()+19);
            }
        }
        return clearHeight-shot.altar.y;
    }
    public static float directorFov(float partial){
        var director=RevelationClient.director();
        if(director==null)return -1;
        var shot=sample(partial);
        if(shot==null || !shot.director || shot.frame>=END[shot.tier]+63)return -1;
        return director.pose(shot.frame)[5];
    }
    public static CameraPose camera(float partial){
        var s=sample(partial);
        if(s==null||!s.director||s.frame>=END[s.tier]+63)return null;
        return RevelationClient.director().camera(s);
    }
    static void draw(RenderLevelStageEvent event){
        var stage=event.getStage();
        if(stage!=RenderLevelStageEvent.Stage.AFTER_SKY && stage!=RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS)return;
        var mc=Minecraft.getInstance();
        float partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var shot=sample(partial);
        if(shot==null || shot.frame<0 || shot.frame>=END[shot.tier]+63)return;
        if(stage==RenderLevelStageEvent.Stage.AFTER_SKY){
            if(shot.director)RevelationClient.director().drawSky(shot.frame);
            return;
        }
        float f=shot.frame;
        int tier=shot.tier,end=END[tier];
        if(f>=end)return;
        var pose=event.getPoseStack();
        var buffers=mc.renderBuffers().bufferSource();
        var camera=event.getCamera();
        Vec3 offset=shot.altar.subtract(camera.getPosition());
        pose.pushPose();
        try{
            pose.translate(offset.x,offset.y-1.023,offset.z);
            pose.pushPose();
            pose.translate(0,.045,0);
            sigil(pose,buffers,tier,3.45f,ease((end-f)/20),0,f);
            pose.popPose();
            if(tier==1 && f>=101){
                Ceremony.lens(new InkPass(pose,buffers,LiveInk.Family.SEAL,false),f);
                LiveInk.Family.SEAL.end(buffers,false);
            }
            var pen=new InkPass(pose,buffers,LiveInk.Family.RITE,false);
            Ceremony.rite(pen,new Sight(camera.rotation()),tier,f,shot.director);
            LiveInk.Family.RITE.end(buffers,false);
        }finally{pose.popPose();}
    }
    static void sigil(PoseStack ps,MultiBufferSource.BufferSource buf,int tier,float radius,float fade,float angle,float frame){
        if(radius<.01 || fade<=0)return;
        var seal=dev.eotp.core.client.fx.LiveInk.Family.SEAL;
        var type=seal.type(false);
        var v=seal.draw(buf,tier,frame<46?1:0,frame/30.);
        ps.pushPose();ps.mulPose(Axis.YP.rotationDegrees(angle));
        for(int j=0;j<4;j++){
            float u=j==1||j==2?1:0,w=j>=2?1:0;
            v.addVertex(ps.last(),(2*u-1)*radius,0,(1-2*w)*radius).setColor(255,255,255,(int)(255*fade))
                .setUv(u,w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(ps.last(),0,1,0);
        }
        ps.popPose();buf.endBatch(type);
    }
}
