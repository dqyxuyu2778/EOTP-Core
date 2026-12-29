package dev.eotp.core.integration.aurora;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The server's sweep tests and the client's ribbons share the exact same 60 Hz landmarks.
 * Body data only describes changes to Cataclysm's native keyframes. */
final class AuroraMotion {
    static final int RAIN=1, SPIN=2, FANG=3, HORIZON=4, ASCEND=5, SKYFALL=6;
    static final int LAUNCH_FRAME=392, LAND_FRAME=408, STAR_FRAME=429, FORM_FRAME=450;
    static final int LANES=99, STROKES=14, CURVE_SAMPLES=418;
    static final int RIM=11, RIBBON=RIM+STROKES, FRONT=RIBBON+STROKES, AFFINE=FRONT+STROKES;
    static final int[] DURATION={0,133,91,168,272,188,AuroraClips.LIFT+174+AuroraClips.RETURN};
    static final String[] PATHS;
    private static final Track[] TRACKS = new Track[5];
    static final float[] SPEAR, BLADE;
    static {
        try (InputStream file=AuroraMotion.class.getResourceAsStream("/assets/eotp_core/aurora/choreo.aur")) {
            if(file==null)throw new IOException("Missing aurora choreography");
            try (var input=new DataInputStream(new java.io.BufferedInputStream(new GZIPInputStream(file,32768),65536))) {
                if(input.readInt()!=0x454f5436)throw new IOException("Bad aurora track format");
                PATHS=new String[input.readUnsignedShort()];
                for(int i=0;i<PATHS.length;i++)PATHS[i]=input.readUTF();
                for(int i=1;i<=4;i++)TRACKS[i]=new Track(input,DURATION[i]);
                if(TRACKS[FANG].height!=AFFINE+STROKES || TRACKS[FANG].width<=CURVE_SAMPLES)
                    throw new IOException("Missing Aurora FANG sweep data");
                SPEAR=floats(input,9*input.readInt());
                BLADE=floats(input,10*input.readInt());
                if(input.read()!=-1)throw new IOException("Aurora trailing data");
            }
        } catch(IOException ex){ throw new ExceptionInInitializerError(ex); }
    }
    static Track at(int move){return TRACKS[move];}
    static final class Track {
        final int count,height,width,groups;
        final byte[] group;
        final short[] clock,pose;
        final float[] root,table;
        Track(DataInputStream in,int duration) throws IOException {
            count=in.readUnsignedShort(); height=in.readUnsignedShort();
            width=in.readUnsignedShort(); groups=in.readUnsignedShort();
            if(count!=duration*3+1||width<count||height<8||groups>PATHS.length)throw new IOException("Aurora clip length");
            group=in.readNBytes(PATHS.length);
            root=floats(in,count*3);
            table=floats(in,width*height*4);
            clock=shorts(in,count*2);
            pose=shorts(in,count*groups*7);
        }
        float value(int row,int index,int field){return table[4*(row*width+index)+field];}
        Vec3 sample(int row,float frame){return vector(table,4*row*width,4,frame,width);}
        Vec3 offset(float frame){return vector(root,0,3,frame,count);}
        private static Vec3 vector(float[] array,int base,int stride,float frame,int limit) {
            float u=Mth.clamp(frame,0,limit-1);
            int x=(int)u, a=base+stride*x,b=base+stride*Math.min(x+1,limit-1);
            float k=u-x;
            return new Vec3(Mth.lerp(k,array[a],array[b]),Mth.lerp(k,array[a+1],array[b+1]),
                    Mth.lerp(k,array[a+2],array[b+2]));
        }
    }
    private static float[] floats(DataInputStream in,int len)throws IOException{
        float[] a=new float[len];
        for(int i=0;i<len;i++)a[i]=in.readFloat();
        return a;
    }
    private static short[] shorts(DataInputStream in,int len)throws IOException{
        short[] a=new short[len];
        for(int i=0;i<len;i++)a[i]=in.readShort();
        return a;
    }
    static Vec3 local(Vec3 v,float yaw){return v.yRot(yaw*Mth.DEG_TO_RAD);}
    static Vec3 world(Vec3 v,float yaw){return v.yRot(-yaw*Mth.DEG_TO_RAD);}
    private static double ease(double f) {f=Mth.clamp(f,0,1);return f*f*(3-2*f);}
    /** Edge and inner contour in the same coordinate frame as motion.glsl.
     * The glint on a finishing stroke may travel past the palm after the steel stops. */
    record Edge(Vec3 rim, Vec3 inset){}
    static Edge edge(Track clip, int j, float k, float now) {
        float index=Mth.clamp(k,0F,1F)*CURVE_SAMPLES;
        int row=AFFINE+j;
        Vec3 pivot=clip.sample(8,160+j);
        Vec3 shift=clip.sample(row,now);
        int f=Mth.clamp((int)now,0,clip.width-2);
        float scale=Mth.lerp(Mth.clamp(now-f,0,1),clip.value(row,f,3),clip.value(row,f+1,3));
        Vec3 rim=pivot.add(clip.sample(RIM+j,index).subtract(pivot).scale(scale)).add(shift);
        Vec3 width=clip.sample(RIBBON+j,index).scale(scale);
        return new Edge(new Vec3(rim.x,Math.max(.071,rim.y),rim.z),width);
    }
    // Solve flight toward the terrain actually locked by the server. The shake is around the buried point.
    static Vec3 direction(float f,Vec3 ground) {
        Track t=at(HORIZON);
        Vec3 arc=t.sample(3,f);
        if(f<=384)return arc.normalize();
        Vec3 launch=t.sample(2,LAUNCH_FRAME);
        Vec3 dir=ground.add(0,-.46,0).subtract(launch).normalize();
        if(f>=LAND_FRAME)return dir.add(arc.subtract(t.sample(3,LAUNCH_FRAME))).normalize();
        return arc.lerp(dir,ease((f-384.)/(LAUNCH_FRAME-384))).normalize();
    }
    static Vec3 lance(float f,Vec3 ground){
        Track t=at(HORIZON);
        Vec3 hand=t.sample(2,Math.min(LAUNCH_FRAME,f));
        if(f<=LAUNCH_FRAME)return hand;
        Vec3 base=ground.add(0,-.46,0);
        Vec3 dir=direction(f,ground);
        if(f>=LAND_FRAME){
            double dt=(f-LAND_FRAME)/60.;
            return base.subtract(dir.scale(4.25-.135*Math.sin(dt*61)*Math.exp(-11.9*dt)));
        }
        double k=(f-LAUNCH_FRAME)/(LAND_FRAME-LAUNCH_FRAME);
        return hand.lerp(base.subtract(dir.scale(4.25)),k*(.76+.24*k));
    }
    static Vec3 center(float f,Vec3 ground) {return ground.add(0,at(HORIZON).sample(6,f).y,0);}
    static Vec3 fall(Vec3 floor, int lane, float age){
        Track clip=at(RAIN);
        Vec3 p=clip.sample(8,lane);
        double t=Mth.clamp(age/12.,0.,1.);
        double h=(1.-t)*(.99+.62*t);
        return floor.add((1+.87*h)*p.y,.125+15.3*h,(1+.87*h)*p.z);
    }
    private AuroraMotion(){}
}
