package dev.eotp.core.integration.aurora;

import com.github.L_Ender.cataclysm.client.animation.Maledictus_Animation;
import com.github.L_Ender.cataclysm.client.animation.Maledictus_Attack_Animation;
import com.github.L_Ender.cataclysm.client.model.entity.Maledictus_Model;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.IntArrays;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

import static dev.eotp.core.integration.aurora.AuroraMotion.*;

final class AuroraRig extends HierarchicalModel<Entity> {
    private final ModelPart model = Maledictus_Model.createBodyLayer().bakeRoot();
    private final Map<String,Integer> indices = new HashMap<>();
    private final Map<String,ModelPart> bones = new LinkedHashMap<>();
    private final AnimationDefinition[] nativeClips = { Maledictus_Animation.IDLE,
            Maledictus_Animation.SHOOT, Maledictus_Attack_Animation.SPIN_SLASHES };
    private final Matrix4f[] world = matrices(), bindPose = matrices(), prev = matrices(), next = matrices();
    private final Matrix4f basis = new Matrix4f().translation(0,1.501F,0).scale(1,-1,-1);
    private final Quaternionf rotation = new Quaternionf();
    private final Vector3f scratch = new Vector3f();
    private final Matrix4f offset = new Matrix4f();
    private final float[] centres,depth;
    private final int[] faces;
    final int[] indicesForGlass;
    final float[] triangles;
    final float[] transforms = new float[16*52];
    private int prevStamp=-1, nextStamp=-1;
    private static Matrix4f[] matrices(){
        Matrix4f[] a=new Matrix4f[PATHS.length];
        Arrays.setAll(a,k->new Matrix4f());
        return a;
    }
    @Override public ModelPart root(){return model;}
    @Override public void setupAnim(Entity e,float a,float b,float c,float d,float f){}
    @Override public Optional<ModelPart> getAnyDescendantWithName(String name){
        var node=bones.get(name);
        return node!=null?Optional.of(node):super.getAnyDescendantWithName(name);
    }

    AuroraRig(){
        if(PATHS.length>52)throw new IllegalStateException("Unexpected number of Maledictus render nodes");
        bones.put("root",model);
        for(int i=0;i<PATHS.length;i++){
            String path=PATHS[i];indices.put(path,i);
            ModelPart node=model;
            for(String name:path.split("/")){
                if(name.isEmpty())continue;
                node=node.getChild(name);
                bones.putIfAbsent(name,node);
            }
        }
        AnimationDefinition idle=nativeClips[0];
        sample(idle,0,world);
        for(int i=0;i<world.length;i++)bindPose[i].set(world[i]);
        var draw=new Draw();
        var identity=new PoseStack().last();
        model.visit(new PoseStack(), (pose,path,id,cube)->{
            draw.part=indices.get(path);
            draw.mat=world[draw.part];
            draw.kind=region(path);
            draw.slot=path.contains("mace")?0:path.contains("bow")?1:path.contains("halberd")?2:-1;
            cube.compile(identity,draw,0,0,-1);
        });
        int count=draw.points.size()/4;
        triangles=new float[14*count*6];centres=new float[3*count];depth=new float[count];
        indicesForGlass=new int[count*6];faces=new int[count];
        int[] order={0,1,2,0,2,3};
        int n=0;
        for(int f=0;f<count;f++){
            for(int j:order){
                float[] pos=draw.points.get(4*f+j);
                System.arraycopy(pos,0,triangles,n,14);
                n+=14;
                for(int a=0;a<3;a++)centres[3*f+a]+=pos[a]/6F;
            }
        }
    }
    private static int region(String p){
        if(p.contains("wing"))return 1;
        if(p.contains("head"))return p.contains("horn")?3:2;
        if(p.contains("cloth"))return 4;
        if(p.contains("mace"))return 5;
        if(p.contains("bow"))return 6;
        if(p.contains("halberd"))return 7;
        if(p.contains("leg"))return 8;
        return p.contains("shoulder")?9:0;
    }
    private void sample(AnimationDefinition clip,int ms,Matrix4f[] out){
        model.getAllParts().forEach(ModelPart::resetPose);
        KeyframeAnimations.animate(this,clip,ms,1F,scratch);
        model.visit(new PoseStack(),(pose,path,id,c)->{
            if(id==0)basis.mul(pose.pose(),out[indices.get(path)]);
        });
    }
    private void read(Track tr,int f,Matrix4f[] out){
        sample(nativeClips[tr.clock[2*f]],tr.clock[2*f+1]&65535,out);
        for(int j=0;j<out.length;j++){
            int p=(tr.groups*f+(tr.group[j]&255))*7;
            short[] q=tr.pose;
            rotation.set(q[p+3]/32760F,q[p+4]/32760F,q[p+5]/32760F,q[p+6]/32760F).normalize();
            offset.translationRotate(q[p]/2048F,q[p+1]/2048F,q[p+2]/2048F,rotation);
            offset.mul(out[j],out[j]);
        }
    }
    Vec3 joint(int i){
        return new Vec3(world[i].m30(),world[i].m31(),world[i].m32());
    }
    private final Quaternionf lift=new Quaternionf();
    private void authored(int move,float frame){
        var clip=AuroraClips.of(move);
        float sample=clip.sample(frame),blend=clip.blend(frame);
        float x=clip.at(sample,0),z=clip.at(sample,2);
        for(int i=0;i<world.length;i++){
            clip.matrix(i,sample,offset,rotation);
            if(blend<1){
                lift.identity().slerp(rotation,blend);
                offset.translationRotate(x+(offset.m30()-x)*blend,offset.m31()*blend,
                        z+(offset.m32()-z)*blend,lift);
            }
            offset.mul(bindPose[i],world[i]);
        }
    }
    void pose(int move,float frame,Matrix4f projection){
        if(move==0){
            sample(nativeClips[0],Math.max(0,Math.round(frame*1000F/60F)),world);
        } else if(move==ASCEND||move==SKYFALL){
            authored(move,frame);
        } else {
            var clip=at(move);
            int i=Math.clamp((int)frame,0,clip.count-1);
            int j=Math.min(i+1,clip.count-1);
            // A delay of one rendered frame is visible at the two charge stops. Keep the cache by clip and frame.
            int a=1000*move+i,b=1000*move+j;
            if(a!=prevStamp){read(clip,i,prev);prevStamp=a;}
            if(b!=nextStamp){read(clip,j,next);nextStamp=b;}
            for(int k=0;k<world.length;k++)prev[k].lerp(next[k],Math.clamp(frame-i,0F,1F),world[k]);
        }
        for(int k=0;k<world.length;k++)world[k].get(transforms,k*16);
        for(int n=0;n<faces.length;n++){
            int p=(int)triangles[n*84+11];
            world[p].transformPosition(centres[3*n],centres[3*n+1],centres[3*n+2],scratch);
            depth[n]=projection.m03()*scratch.x+projection.m13()*scratch.y+projection.m23()*scratch.z;
            faces[n]=n;
        }
        IntArrays.quickSort(faces,(a,b)->{
            int k=Float.compare(depth[b],depth[a]);
            return k==0?Integer.compare(a,b):k;
        });
        for(int i=0;i<faces.length;i++)for(int j=0;j<6;j++)indicesForGlass[6*i+j]=6*faces[i]+j;
    }
    private static final class Draw implements VertexConsumer{
        int part,kind,slot;
        float x,y,z,u,v;
        Matrix4f mat;
        final List<float[]> points=new ArrayList<>();
        final Vector3f p=new Vector3f();
        public VertexConsumer addVertex(float x,float y,float z){this.x=x;this.y=y;this.z=z;return this;}
        public VertexConsumer setColor(int r,int g,int b,int a){return this;}
        public VertexConsumer setUv(float u,float v){this.u=u;this.v=v;return this;}
        public VertexConsumer setUv1(int u,int v){return this;}
        public VertexConsumer setUv2(int u,int v){return this;}
        public VertexConsumer setNormal(float a,float b,float c){
            mat.transformPosition(x,y,z,p);
            points.add(new float[]{x,y,z,u,v,a,b,c,p.x,p.y,p.z,part,kind,slot});return this;
        }
    }
}

