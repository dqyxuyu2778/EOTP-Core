package dev.eotp.core.integration.fieryiron;

import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Ignis_Entity;
import com.github.L_Ender.lionfishapi.server.animation.Animation;
import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class OdachiMotion {
    static final List<Move> MOVES = new ArrayList<>();
    static final String[] BONES;
    static final Move FINALE;
    private static final int RATE;
    record Move(String name, Animation original, Animation action, int duration, float[][] frames) {
        float sample(float t,int index,boolean rotation) {
            float phase=Mth.clamp(t*RATE,0,frames.length-1);
            int k=(int)phase;
            float a=frames[k][index], b=frames[Math.min(k+1,frames.length-1)][index];
            float delta=b-a;
            return a+(phase-k)*(rotation?(float)Math.atan2(Math.sin(delta),Math.cos(delta)):delta);
        }
        Vec3 edge(float t,int station) {
            return chord(t,station*4);
        }
        Vec3 chord(float t,int station) {
            int k=BONES.length*6+station*3;
            return new Vec3(sample(t,k,false),sample(t,k+1,false),sample(t,k+2,false));
        }
    }
    static {
        try(var in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(
                Objects.requireNonNull(OdachiMotion.class.getResourceAsStream("/data/eotp_core/fiery_iron/odachi_recast.bin.gz")))))) {
            if(in.readInt()!=0x4f444332) throw new IOException("Unknown odachi motion format");
            BONES=new String[in.readUnsignedShort()];
            for(int i=0;i<BONES.length;i++) BONES[i]=in.readUTF();
            int count=in.readUnsignedShort();
            RATE=in.readUnsignedShort();
            if(count!=6||RATE!=6||BONES.length!=42)throw new IOException("Unexpected odachi rig");
            Move finale=null;
            for(int i=0;i<count;i++) {
                String name=in.readUTF();
                int duration=in.readUnsignedShort(), stride=BONES.length*6+27;
                if(duration<1||duration>256)throw new IOException("Invalid odachi clock");
                float[][] frames=new float[RATE*duration+1][stride];
                float[] min=new float[stride],step=new float[stride];
                for(int j=0;j<stride;j++)min[j]=in.readFloat();
                for(int j=0;j<stride;j++)step[j]=in.readFloat();
                for(int j=0;j<stride;j++)for(var f:frames)f[j]=min[j]+in.readUnsignedShort()*step[j];
                if(name.equals("FRACTURE")){
                    finale=new Move(name,null,null,duration,frames);
                }else{
                    MOVES.add(move(name,duration,frames));
                    if(name.equals("REINFORCED_SMASH"))MOVES.add(move("REINFORCED_SMASH_SOUL",duration,frames));
                }
            }
            FINALE=Objects.requireNonNull(finale);
            if(in.read()!=-1) throw new IOException("Trailing odachi motion data");
        } catch(IOException|ReflectiveOperationException ex){throw new ExceptionInInitializerError(ex);}
    }
    private static Move move(String name,int duration,float[][] frames)throws ReflectiveOperationException{
        return new Move(name,(Animation)Ignis_Entity.class.getField(name).get(null),Animation.create(duration),duration,frames);
    }
    static Move find(Animation action) {
        for(var m:MOVES) if(m.action==action || m.original==action) return m;
        return null;
    }
}
