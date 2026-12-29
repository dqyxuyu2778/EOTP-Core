package dev.eotp.core.integration.voidschool;

import java.io.*;
import java.util.zip.GZIPInputStream;

/** Per-hand vector brush calibration. No picture frames or per-realm sprite atlas. */
final class RuneTwinProfile {
    private static final RuneTwinProfile[][] byFrame=load();
    static final int POINTS=73;
    final boolean white;
    final float[] offset=new float[POINTS],half=new float[POINTS],light=new float[POINTS];
    final int hit;
    private RuneTwinProfile(DataInputStream in,int strike)throws IOException{
        hit=strike;
        white=in.readBoolean();
        for(int i=0;i<POINTS;i++){
            offset[i]=(in.readUnsignedByte()-128)/23f;
            half[i]=in.readUnsignedByte()/36f;
            light[i]=in.readUnsignedByte()/255f;
        }
    }
    static RuneTwinProfile get(int frame, int hit,boolean left){
        if(frame<0||frame>=byFrame.length)return null;
        var result=byFrame[frame][left?1:0];
        return result!=null&&result.hit==hit?result:null;
    }
    private static RuneTwinProfile[][] load(){
        var q=new RuneTwinProfile[530][2];
        try(var stream=RuneTwinProfile.class.getResourceAsStream("/assets/eotp_core/rune_twins/stroke_profiles.bin.gz")){
            if(stream==null)return q;
            try(var in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(stream)))){
                if(in.readInt()!=0x52435331)throw new IOException("Invalid stroke guide");
                int count=in.readUnsignedShort();
                if(in.readUnsignedShort()!=POINTS||count>1060)throw new IOException("Unknown guide resolution");
                for(int i=0;i<count;i++){
                    int f=in.readUnsignedShort(),h=in.readUnsignedByte(),side=in.readUnsignedByte();
                    if(f>=530 || side>1 || h>=15 || q[f][side]!=null)throw new IOException("Invalid hand/time");
                    q[f][side]=new RuneTwinProfile(in,h);
                }
                if(in.read()!=-1)throw new IOException("Trailing data");
            }
        }catch(IOException ex){
            System.getLogger("eotp_core").log(System.Logger.Level.WARNING,"Falling back to native swing widths",ex);
            return new RuneTwinProfile[530][2];
        }
        return q;
    }
}
