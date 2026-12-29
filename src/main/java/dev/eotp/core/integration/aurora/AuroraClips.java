package dev.eotp.core.integration.aurora;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Shared 120 Hz corrections to the mod's bind pose. No client model or GL dependency. */
final class AuroraClips {
    static final int LIFT=16, RETURN=6, BEAMS=159;
    static final float ABSENT=-64;
    static final int STRIDE=12;
    private AuroraClips(){}

    static DataInputStream open(String path,int magic) throws IOException {
        var stream=AuroraClips.class.getResourceAsStream("/assets/eotp_core/aurora/"+path+".aur");
        if(stream==null)throw new IOException("Missing aurora/"+path);
        try {
            var in=new DataInputStream(new java.io.BufferedInputStream(new GZIPInputStream(stream,32768),65536));
            if(in.readInt()!=magic)throw new IOException("Bad header for "+path);
            return in;
        } catch (IOException e) {stream.close();throw e;}
    }
    static float[] readFloats(DataInputStream in,int count) throws IOException {
        float[] data=new float[count];
        for(int i=0;i<count;i++)data[i]=in.readFloat();
        return data;
    }
    private static class Ascension {static final Clip CLIP=new Clip("ascend",1129,13,9);}
    private static class Skyfall {
        static final Clip CLIP=new Clip("skyfall",1045,1,3);
        static final Beam[][] LAYOUTS=load();
        private static Beam[][] load(){
            try(var in=open("skyfall/pillars",0x534b5933)){
                Beam[][] result=new Beam[2][BEAMS];
                for(Beam[] row:result)for(int i=0;i<row.length;i++)row[i]=new Beam(readFloats(in,STRIDE));
                if(in.read()!=-1)throw new IOException("Extra skyfall events");
                return result;
            } catch(IOException ex){throw new ExceptionInInitializerError(ex);}
        }
    }
    static Clip of(int move){
        return switch(move){
            case AuroraMotion.ASCEND->Ascension.CLIP;
            case AuroraMotion.SKYFALL->Skyfall.CLIP;
            default->throw new IllegalArgumentException("Aurora clip "+move);
        };
    }
    static Beam[] beams(int layout){return Skyfall.LAYOUTS[layout&1];}

    record Beam(float[] row) {
        float x(){return row[0];}
        float z(){return row[1];}
        float fire(){return row[2];}
        float warn(){return row[3];}
        float end(){return fire()+row[7];}
        float radius(){return row[4]*(.634F+.125F*row[9]);}
        float height(float t){
            float k=Mth.clamp((t-fire())/.089F,0,1);
            return row[5]*k*(1.44F-.44F*k);
        }
        boolean announced(float t){return t>=warn()&&t<end();}
        boolean live(float t){return t>=fire()&&t<end();}
        boolean large(){return row[9]>.5F;}
    }
    static float smooth(float start,float stop,float value){
        float t=Mth.clamp((value-start)/(stop-start),0,1);
        return t*t*(3-2*t);
    }
    static float beat(float t){
        if(t<=5.25F)return t;
        return t>=5.9F?t-.4F:5.25F+(t-5.25F)*(.25F/.65F);
    }
    static final class Clip {
        final int count,bones,extra,lanes;
        private final byte[] groups;
        private final short[] transforms;
        private final float[] curves;

        Clip(String name,int length,int channels,int width){
            try(var in=open(name+"/pose",0x41555232)){
                count=in.readUnsignedShort();bones=in.readUnsignedShort();extra=in.readUnsignedShort();
                int groupCount=in.readUnsignedShort();lanes=in.readUnsignedShort();
                if(count!=length||bones!=AuroraMotion.PATHS.length||extra!=channels||lanes!=width||
                        groupCount>extra+bones||groupCount<=0)throw new IOException("Bad pose "+name);
                groups=in.readNBytes(bones+extra);
                for(byte index:groups)if((index&255)>=groupCount)throw new IOException("Unknown motion group");
                curves=readFloats(in,count*lanes);
                transforms=new short[groupCount*count*7];
                for(int g=0;g<groupCount;g++)for(int channel=0;channel<7;channel++){
                    short v=0;
                    for(int f=0;f<count;f++){
                        v+=in.readShort();
                        transforms[(g*count+f)*7+channel]=v;
                    }
                }
                if(in.read()!=-1)throw new IOException("Trailing pose data");
            }catch(IOException ex){throw new ExceptionInInitializerError(ex);}
        }
        float sample(float frame){return Mth.clamp((frame-(extra==1?LIFT*3:0))*2,0,count-1);}
        float at(float sample,int lane){
            int f=(int)sample;
            return Mth.lerp(sample-f,curves[f*lanes+lane],curves[Math.min(f+1,count-1)*lanes+lane]);
        }
        Vec3 vec(float sample,int lane){
            return new Vec3(at(sample,lane),at(sample,lane+1),at(sample,lane+2));
        }
        float blend(float frame){
            return extra==1?smooth(0,3*LIFT,frame)*(1-smooth(3*(LIFT+174),3*(LIFT+174+RETURN),frame)):1F;
        }
        Vec3 position(float frame){
            float u=sample(frame);
            Vec3 p=vec(u,0);
            return new Vec3(p.x,Math.max(0,p.y)*blend(frame),p.z);
        }
        /** nlerp between adjacent corrected samples on the short quaternion arc. */
        void matrix(int bone,float sample,Matrix4f out,Quaternionf q) {
            int f=(int)sample, i=((groups[bone]&255)*count+f)*7,j=f+1<count?i+7:i;
            short[] a=transforms;
            float b=sample-f, v=1-b;
            float x=(v*a[i]+b*a[j])/1536F,y=(v*a[i+1]+b*a[j+1])/1536F,z=(v*a[i+2]+b*a[j+2])/1536F;
            float dot=0;
            for(int c=3;c<7;c++)dot+=(float)a[i+c]*a[j+c];
            if(dot<0)b=-b;
            q.set(v*a[i+3]+b*a[j+3],v*a[i+4]+b*a[j+4],v*a[i+5]+b*a[j+5],v*a[i+6]+b*a[j+6]).normalize();
            out.translationRotate(x,y,z,q);
        }
    }
}
