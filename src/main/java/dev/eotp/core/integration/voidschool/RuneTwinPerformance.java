package dev.eotp.core.integration.voidschool;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import net.minecraft.server.packs.resources.ResourceManager;
import dev.eotp.core.EOTPCore;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Identical reference clock for joints, both sword blades and the two independently rolled strokes. */
final class RuneTwinPerformance {
    static final int TORSO=0, HEAD=1, RIGHT_UPPER=2, RIGHT_FOREARM=3, RIGHT_THIGH=4, RIGHT_SHIN=5,
        LEFT_UPPER=6, LEFT_FOREARM=7, LEFT_THIGH=8, LEFT_SHIN=9, RIGHT_SWORD=10, LEFT_SWORD=11;
    record Joint(float x,float y,float z,Quaternionf rotation) {
        void apply(PoseStack pose) {
            pose.translate(x/16f,y/16f,z/16f);
            pose.mulPose(rotation);
        }
    }
    record Stroke(int hit,boolean left,float exposure,float width,float[] xyz,float[] normals,float[] opacity) {}
    record Flash(float[] apex,float[][] contours) {}
    record Frame(int poseFrame,Joint[] joints,Stroke[] strokes,Flash flash) {}
    record Contact(int hit,int frame,float[] position) {}
    private static final int SAMPLES=73;
    private record Key(int time, Joint[] joints, Curve[] curves, Flash flash) {}
    private record Curve(int hit, boolean left, float exposure, float width, byte[] knots, float[] parameters) {
        Curve(DataInputStream in, int hit, boolean left, float phase, float width, int n) throws IOException {
            this(hit,left,phase,width,new byte[n],new float[7*n]);
            if(n<2)throw new IOException("Missing stroke ends");
            int last=-1;
            for(int i=0;i<n;i++){
                int index=in.readUnsignedByte();
                if(index<=last || index>=SAMPLES)throw new IOException("Invalid blade knot");
                last=index;
                knots[i]=(byte)index;
                for(int k=0;k<6;k++)parameters[i*7+k]=in.readShort()/(k<3?48f:16384f);
                parameters[i*7+6]=in.readUnsignedByte()/255f;
            }
            if(knots[0]!=0 || last!=SAMPLES-1)throw new IOException("Unanchored stroke");
        }

        // Reconstruct the hand rail only when it is visible. Blend in place across time,
        // never between different hands or different strike IDs.
        void rail(float[] points, float[] normals, float[] alpha, float weight) {
            for(int i=1;i<knots.length;i++){
                int from=knots[i-1], to=knots[i], b=(i-1)*7;
                for(int s=from;s<to+(to==SAMPLES-1?1:0);s++){
                    float u=(s-from)/(float)(to-from);
                    for(int k=0;k<7;k++){
                        float v=parameters[b+k]+(parameters[b+7+k]-parameters[b+k])*u;
                        if(k<3) points[s*3+k]+=weight*v;
                        else if(k<6) normals[s*3+k-3]+=weight*v;
                        else alpha[s]+=weight*v;
                    }
                }
            }
        }
        Stroke sample(Key next,float t) {
            Curve target=this;
            for(var c:next.curves) {
                if(c.hit==hit && c.left==left && c.exposure>=exposure) {target=c;break;}
            }
            float[] points=new float[3*SAMPLES], normals=new float[3*SAMPLES], alpha=new float[SAMPLES];
            if(target==this)t=0;
            rail(points,normals,alpha,1-t);
            if(t>0)target.rail(points,normals,alpha,t);
            for(int s=0;s<SAMPLES;s++){
                int i=s*3;
                float x=normals[i],y=normals[i+1],z=normals[i+2];
                float len=(float)Math.sqrt(x*x+y*y+z*z);
                if(len>.0001f){
                    normals[i]/=len;normals[i+1]/=len;normals[i+2]/=len;
                }
            }
            return new Stroke(hit,left,exposure+(target.exposure-exposure)*t,
                    width+(target.width-width)*t,points,normals,alpha);
        }
    }
    private final Key[] poses;
    final Contact[] contacts;

    RuneTwinPerformance(ResourceManager manager) throws IOException {
        this(manager.open(EOTPCore.id("rune_twins/blade.curves.gz")));
    }

    RuneTwinPerformance(java.io.InputStream stream) throws IOException {
        try (stream;var in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(stream)))) {
            if(in.readInt()!=0x52545032||in.readUnsignedShort()!=530||in.readUnsignedByte()!=12)
                throw new IOException("Unknown twin rune motion");
            poses=new Key[530];
            int count=bound(in.readUnsignedShort(),poses.length),last=-1;
            for(int k=0;k<count;k++){
                int time=bound(in.readUnsignedShort(),poses.length-1);
                if(time<=last || (k==0 && time!=0))throw new IOException("Invalid rune clock");
                Joint[] joints=new Joint[12];
                for(int j=0;j<joints.length;j++){
                    float[] p=values(in,3,64), r=values(in,9,16384);
                    Matrix3f basis=new Matrix3f(r[0],r[3],r[6],r[1],r[4],r[7],r[2],r[5],r[8]);
                    joints[j]=new Joint(p[0],p[1],p[2],new Quaternionf().setFromNormalized(basis).normalize());
                }
                Curve[] curves=new Curve[bound(in.readUnsignedByte(),2)];
                for(int i=0;i<curves.length;i++){
                    curves[i]=new Curve(in,bound(in.readUnsignedByte(),14),in.readBoolean(),
                        in.readUnsignedShort()/65535f,in.readUnsignedShort()/256f,bound(in.readUnsignedByte(),SAMPLES));
                }
                int sides=bound(in.readUnsignedByte(),2);Flash flash=null;
                if(sides!=0){
                    float[] apex=values(in,3,48);float[][] contours=new float[sides][];
                    for(int i=0;i<sides;i++)contours[i]=values(in,3*bound(in.readUnsignedByte(),64),48);
                    flash=new Flash(apex,contours);
                }
                poses[time]=new Key(time,joints,curves,flash);
                last=time;
            }
            if(poses[0]==null)throw new IOException("No opening pose");
            for(int i=1;i<poses.length;i++)if(poses[i]==null)poses[i]=poses[i-1];
            contacts=new Contact[bound(in.readUnsignedByte(),16)];
            for(int c=0;c<contacts.length;c++)
                contacts[c]=new Contact(bound(in.readUnsignedByte(),15),bound(in.readUnsignedShort(),529),values(in,3,64));
            if(in.read()!=-1)throw new IOException("Trailing twin rune path controls");
        }
    }

    Joint[] joints(int tick){return poses[tick].joints;}

    Frame sample(float clock) {
        int index=Math.clamp((int)clock,0,poses.length-1);
        Key a=poses[index],b=poses[Math.min(index+1,poses.length-1)];
        // Retain intentional hit stops and the instantaneous cuts between opposite sides.
        float u=a==b || Math.abs(a.joints[TORSO].x-b.joints[TORSO].x)>48 ? 0:Math.clamp(clock-index,0,1);
        Joint[] pose=a.joints;
        if(u>0){
            pose=new Joint[12];
            for(int i=0;i<pose.length;i++){
                Joint x=a.joints[i],y=b.joints[i];
                pose[i]=new Joint(x.x+(y.x-x.x)*u,x.y+(y.y-x.y)*u,x.z+(y.z-x.z)*u,
                        x.rotation.slerp(y.rotation,u,new Quaternionf()));
            }
        }
        Stroke[] strokes=new Stroke[a.curves.length];
        for(int i=0;i<strokes.length;i++)strokes[i]=a.curves[i].sample(b,u);
        return new Frame(a.time,pose,strokes,a.flash);
    }
    private static int bound(int n,int limit) throws IOException {
        if(n>limit)throw new IOException("Invalid twin rune performance value: "+n);
        return n;
    }
    private static float[] values(DataInputStream in,int n,float scale) throws IOException {
        float[] array=new float[n];for(int i=0;i<n;i++)array[i]=in.readShort()/scale;return array;
    }
}
