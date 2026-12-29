package dev.eotp.core.integration.behemoth;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import java.io.*;
import dev.eotp.core.client.fx.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

final class HymnRig implements Canticle.Score {
    private final List<Bone> tracks=new ArrayList<>();
    @Override public Canticle.P cue(int index,double tick,int channel){
        Bone b=tracks.get(index);
        Track q=channel==0?b.pos:channel==1?b.rot:b.scale;
        float d=channel==2?1:0,t=(float)tick;
        return new Canticle.P(q.get(t,0,d),q.get(t,1,d),q.get(t,2,d));
    }
    private record Track(float[] keys) {
        float get(float time,int c,float fallback){
            int n=keys.length/5;if(n==0)return fallback;
            int lo=0,hi=n;
            while(lo<hi){int mid=(lo+hi)>>>1;if(keys[mid*5]<=time)lo=mid+1;else hi=mid;}
            if(lo==0)return keys[1+c];int a=(lo-1)*5;
            if(lo==n || keys[a+4]!=0)return keys[a+1+c];
            float f=(time-keys[a])/(keys[a+5]-keys[a]);
            return keys[a+1+c]+f*(keys[a+6+c]-keys[a+1+c]);
        }
    }
    private record Batch(ResourceLocation fx,float[] vertices){}
    private record Bone(String name,float[] p,Track pos,Track rot,Track scale,List<Batch> batches,List<Bone> children){}
    private static final ResourceLocation SPENT_LAMPS=texture("death_spent_lamps");
    private int sceneId;
    private final List<Bone> roots=new ArrayList<>();
    static final ResourceLocation[] SKINS=new ResourceLocation[48];
    static {for(int i=0;i<48;i++)SKINS[i]=texture("skin_"+i);}
    private static ResourceLocation texture(String n){return ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID,"textures/entity/hymn_behemoth/"+n+".png");}
    static HymnRig load(ResourceManager resources,int id){
        var rig=new HymnRig();rig.sceneId=id;
        try(var in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(resources.open(EOTPCore.id("hymn_behemoth/"+id+".bin.gz")))))){
            List<Bone> bones=rig.tracks;int n=in.readInt();
            for(int i=0;i<n;i++){
                String name=in.readUTF();int parent=in.readInt();float[] p=floats(in,6);
                Track[] tracks=new Track[3];for(int k=0;k<3;k++)tracks[k]=new Track(floats(in,in.readInt()*5));
                List<Batch> batches=new ArrayList<>();int count=in.readInt();
                for(int k=0;k<count;k++){String tex=in.readUTF();batches.add(new Batch(tex.equals("skin")?null:texture(tex),floats(in,in.readInt())));}
                Bone b=new Bone(name,p,tracks[0],tracks[1],tracks[2],batches,new ArrayList<>());bones.add(b);
                (parent<0?rig.roots:bones.get(parent).children).add(b);
            }
        }catch(IOException e){throw new UncheckedIOException("Loading Hymn rig "+id,e);}
        return rig;
    }
    private static float[] floats(DataInputStream in,int n)throws IOException{float[] a=new float[n];for(int i=0;i<n;i++)a[i]=in.readFloat();return a;}
    void render(PoseStack p,MultiBufferSource buffers,int light,int skin,float t){
        render(p,buffers,light,skin,t,null);
    }
    void render(PoseStack p,MultiBufferSource buffers,int light,int skin,float t,org.joml.Quaternionf shoulderTurn){
        p.pushPose();p.scale(1/16f,1/16f,1/16f);
        for(Bone b:roots){
            if(sceneId==5 && !b.name.equals("monstrosity"))continue;
            p.pushPose();
            if(sceneId==3 && !b.name.equals("monstrosity"))p.translate(104,0,-69);
            draw(b,p,buffers,light,SKINS[Math.floorMod(skin,48)],t,shoulderTurn);p.popPose();
        }
        p.popPose();
    }
    private void draw(Bone b,PoseStack p,MultiBufferSource buffers,int light,ResourceLocation skin,float t,org.joml.Quaternionf shoulderTurn){
        float sx=b.scale.get(t,0,1),sy=b.scale.get(t,1,1),sz=b.scale.get(t,2,1);
        if(Math.max(Math.abs(sx),Math.max(Math.abs(sy),Math.abs(sz)))<.0001)return;
        p.pushPose();float[] o=b.p;
        p.translate(o[0]+b.pos.get(t,0,0),o[1]+b.pos.get(t,1,0),o[2]+b.pos.get(t,2,0));
        if(shoulderTurn!=null && b.name.equals("right_arm"))p.mulPose(shoulderTurn);
        float rx=o[3]+b.rot.get(t,0,0),ry=o[4]+b.rot.get(t,1,0),rz=o[5]+b.rot.get(t,2,0);
        if(rz!=0)p.mulPose(Axis.ZP.rotationDegrees(rz));if(ry!=0)p.mulPose(Axis.YP.rotationDegrees(ry));if(rx!=0)p.mulPose(Axis.XP.rotationDegrees(rx));
        // Flat authored meshes can have one zero axis. Keep the normal matrix finite.
        if(sx!=1||sy!=1||sz!=1)p.scale(nonzero(sx),nonzero(sy),nonzero(sz));
        p.translate(-o[0],-o[1],-o[2]);
        geometry(b,p,buffers,light,skin,t);
        for(Bone g:b.children)draw(g,p,buffers,light,skin,t,shoulderTurn);
        p.popPose();
    }
    private void geometry(Bone b,PoseStack p,MultiBufferSource buffers,int light,ResourceLocation skin,float t){
        for(var batch:b.batches){
            boolean fx=batch.fx!=null && !SPENT_LAMPS.equals(batch.fx);
            if(fx&&(sceneId==2||sceneId==3)){
                Canticle.focus(InkPass.solid(p,buffers,LiveInk.Family.HYMN),batch.vertices,sceneId==3,t);
                continue;
            }
            var v=buffers.getBuffer(fx?RenderType.entityTranslucentEmissive(batch.fx):RenderType.entityCutoutNoCull(batch.fx==null?skin:batch.fx));
            float[] a=batch.vertices;var pose=p.last();int brightness=fx?LightTexture.FULL_BRIGHT:light;
            if(fx) HymnBloom.collect(batch.fx,a,pose.pose());
            for(int i=0;i<a.length;i+=8)v.addVertex(pose,a[i],a[i+1],a[i+2]).setColor(-1).setUv(a[i+3],a[i+4])
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(brightness).setNormal(pose,a[i+5],a[i+6],a[i+7]);
        }
    }
    private static float nonzero(float x){return Math.abs(x)<.00001f?.00001f:x;}
}
