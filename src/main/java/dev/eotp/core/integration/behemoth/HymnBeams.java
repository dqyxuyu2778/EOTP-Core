package dev.eotp.core.integration.behemoth;

import java.io.*;
import java.util.Objects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import org.joml.Vector3f;

final class HymnBeams {
    static final double REACH=16;
    static final int[] COLORS={0x54BFFF,0xFF79C7,0x70F4A5};
    private static final Vec3[][] PALMS=readPalms();
    private static Vec3[][] readPalms(){
        try(var in=new DataInputStream(Objects.requireNonNull(HymnBeams.class.getResourceAsStream("/assets/eotp_core/hymn_behemoth/palms.bin")))){
            Vec3[][] poses=new Vec3[9][151];
            for(Vec3[] frames:poses)for(int i=0;i<frames.length;i++)frames[i]=new Vec3(in.readFloat(),in.readFloat(),in.readFloat());
            return poses;
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    static Vec3 palm(int skill,float t){
        double s=Math.clamp(t,0,150);int i=(int)s;
        return PALMS[skill][i].lerp(PALMS[skill][Math.min(150,i+1)],s-i);
    }
    private record Arm(Vec3 pivot,Vec3 down,org.joml.Quaternionf parent) {}
    private static final Arm[] ARM=readArm();
    private static Arm[] readArm(){
        try(var in=new DataInputStream(Objects.requireNonNull(HymnBeams.class.getResourceAsStream("/assets/eotp_core/hymn_behemoth/laser_arm.bin")))){
            Arm[] frames=new Arm[151];
            for(int i=0;i<frames.length;i++){
                Vec3 shoulder=new Vec3(in.readFloat(),in.readFloat(),in.readFloat());
                Vec3 down=new Vec3(in.readFloat(),in.readFloat(),in.readFloat());
                var matrix=new org.joml.Matrix3f();
                for(int row=0;row<3;row++)for(int col=0;col<3;col++)matrix.set(col,row,in.readFloat());
                frames[i]=new Arm(shoulder,down,new org.joml.Quaternionf().setFromNormalized(matrix));
            }
            return frames;
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    record AimPose(Vec3 palm,org.joml.Quaternionf shoulderTurn) {}
    static AimPose aimPose(HymnBehemoth boss,float t){
        float age=Math.clamp(t,0,150);int i=(int)age;float f=age-i;
        Arm a=ARM[i],b=ARM[Math.min(i+1,150)];
        Vec3 pivot=a.pivot.lerp(b.pivot,f),down=a.down.lerp(b.down,f).normalize();
        var parent=new org.joml.Quaternionf(a.parent).slerp(b.parent,f);
        Vec3 offset=palm(HymnBehemoth.Move.LASERS.ordinal(),age).subtract(pivot);
        Vec3 target=boss.aim().subtract(boss.position()).yRot((float)Math.toRadians(boss.facing()-180));
        float weight=Math.clamp((t-5.6f)/8.4f,0,1)*Math.clamp((82.4f-t)/9.2f,0,1);
        var turn=new org.joml.Quaternionf();
        Vec3 point=pivot.add(offset);
        for(int j=0;j<5;j++){
            Vec3 direction=target.subtract(point).normalize();
            if(direction.lengthSqr()<.5)break;
            turn.rotationTo(down.toVector3f(),direction.toVector3f());
            point=pivot.add(new Vec3(turn.transform(offset.toVector3f())));
        }
        turn=new org.joml.Quaternionf().slerp(turn,weight);
        point=pivot.add(new Vec3(turn.transform(offset.toVector3f())));
        var local=new org.joml.Quaternionf(parent).conjugate().mul(turn).mul(parent);
        return new AimPose(boss.local(point),local);
    }
    record Ray(Vec3 start,Vec3 end,boolean hit, Vec3 normal){}
    static Ray ray(HymnBehemoth boss,float age,int lane){
        Vec3 palm=aimPose(boss,age).palm(),to=boss.aim().subtract(palm),axis=to.normalize();
        if(axis.lengthSqr()<.5)axis=Vec3.directionFromRotation(0,boss.facing());
        Vec3 right=axis.cross(Math.abs(axis.y)>.99?new Vec3(1,0,0):new Vec3(0,1,0)).normalize(),up=right.cross(axis);
        double sec=age/20.,angle=Math.toRadians(78+(sec-.98)*215+120*lane);
        Vec3 spoke=right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
        Vec3 start=palm.add(axis.scale(.3125)).add(spoke.scale(.375));
        double phase=(sec-.94)/1.08-lane/3.;
        double u=Math.clamp((Math.abs(phase-Math.rint(phase))-.045)/.22,0,1);
        double tight=-Math.atan2(.375,Math.max(.1,to.length()-.3125));
        double spread=tight+(Math.toRadians(10.5)-tight)*u*u*(3-2*u);
        Vec3 dir=axis.scale(Math.cos(spread)).add(spoke.scale(Math.sin(spread)));
        BlockHitResult hit=boss.level().clip(new ClipContext(start,start.add(dir.scale(REACH)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,boss));
        return new Ray(start,hit.getLocation(),hit.getType()==HitResult.Type.BLOCK,Vec3.atLowerCornerOf(hit.getDirection().getNormal()));
    }
    static void sparks(ServerLevel w,Vec3 p,Vec3 normal,int lane,int count){
        int rgb=COLORS[lane];var dust=new DustParticleOptions(new Vector3f((rgb>>16)/255f,((rgb>>8)&255)/255f,(rgb&255)/255f),.93f);
        Vec3 origin=p.add(normal.scale(.08));
        w.sendParticles(dust,origin.x,origin.y,origin.z,count,.13,.13,.13,.05);
        for(int i=0;i<Math.min(count,6);i++){
            Vec3 v=normal.scale(.12+w.random.nextDouble()*.2).add((w.random.nextDouble()-.5)*.25,.07,(w.random.nextDouble()-.5)*.25);
            w.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,origin.x,origin.y,origin.z,0,v.x,v.y,v.z,1);
        }
    }
}
