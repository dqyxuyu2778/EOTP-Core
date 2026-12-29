package dev.eotp.core.integration.fieryiron;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared by the authoritative impact test and the client. Times are in ticks, distances in blocks. */
final class ArenaBarrage {
    static final int DURATION = 174;
    static final List<List<Cut>> BY_TICK;
    static final float[][][] POSE;
    static final int[] ACCENTS = {29,34,41,48,54,61,69,75,82,89,97,103,111,117,125,132,139,146,152};

    record Cut(float start, Vec3 center, Vec3 axis, Vec3 side, Vec3 normal, float length,
               float width, float depth, float bias, float travel, float hold, float life,
               float seed, boolean main) {
        double left(double age) { return bias * Math.pow(1-Mth.clamp(age/travel,0,1),4); }
        double right(double age) { return 1-(1-bias)*Math.pow(1-Mth.clamp(age/travel,0,1),2.8); }
        double opening(double age) {
            double fade=Mth.clamp((age-travel-hold)/(life-travel-hold),0,1);
            return Mth.clamp(age/.22,0,1)*(1-Math.pow(fade,2.5));
        }
        Vec3 point(double u) { return center.add(axis.scale((u-.5)*length)); }
        boolean hits(AABB box, int tick) {
            double age=Math.min(tick-start,life);
            if (age<=0 || tick-1>=start+life) return false;
            Vec3 from=point(0), to=point(1);
            // Bound the visible folded cross section independently along each world axis.
            double w=width*4.95, d=width*4.95;
            AABB broad=box.inflate(Math.abs(side.x)*w*1.1+Math.abs(normal.x)*d*1.24,
                    Math.abs(side.y)*w*1.1+Math.abs(normal.y)*d*1.24,
                    Math.abs(side.z)*w*1.1+Math.abs(normal.z)*d*1.24);
            return broad.contains(from) || broad.contains(to) || broad.clip(from,to).isPresent();
        }
    }

    static {
        var buckets=new ArrayList<List<Cut>>(DURATION+1);
        for(int i=0;i<=DURATION;i++) buckets.add(new ArrayList<>());
        try(var in=new DataInputStream(new BufferedInputStream(Objects.requireNonNull(
                ArenaBarrage.class.getResourceAsStream("/data/eotp_core/fiery_iron/arena_barrage.bin"))))) {
            if(in.readInt()!=0x46494231) throw new IOException("Unknown arena barrage format");
            int count=in.readUnsignedShort();
            for(int i=0;i<count;i++) {
                Cut c=new Cut(in.readFloat(),vec(in),vec(in),vec(in),vec(in),in.readFloat(),in.readFloat(),
                    in.readFloat(),in.readFloat(),in.readFloat(),in.readFloat(),in.readFloat(),in.readFloat(),in.readBoolean());
                for(int k=(int)c.start();k<=Math.ceil(c.start()+c.life())+1;k++) buckets.get(k).add(c);
            }
            int frames=in.readUnsignedByte(),bones=in.readUnsignedByte();
            POSE=new float[frames][bones][6];
            for(float[][] frame:POSE) for(float[] joint:frame) for(int k=0;k<6;k++) joint[k]=in.readFloat();
            if(in.read()!=-1) throw new IOException("Trailing arena barrage data");
        } catch(IOException e) { throw new UncheckedIOException(e); }
        BY_TICK=List.copyOf(buckets);
    }
    private static Vec3 vec(DataInputStream in) throws IOException {
        return new Vec3(in.readFloat(),in.readFloat(),in.readFloat());
    }
    private ArenaBarrage() {}
}
