package dev.eotp.core.integration.behemoth;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import org.joml.Vector3f;

public final class EclipseField extends Entity {
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(EclipseField.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> OWNER=SynchedEntityData.defineId(EclipseField.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> TRACK=SynchedEntityData.defineId(EclipseField.class,EntityDataSerializers.VECTOR3);
    private static final List<EntityDataAccessor<Vector3f>> LOCKS=IntStream.range(0,9)
        .mapToObj(i->SynchedEntityData.defineId(EclipseField.class,EntityDataSerializers.VECTOR3)).toList();
    static final double[] ANGLES={3.35,5.80,2.02,4.32,.39,3,5.05,2.58,.95};
    public EclipseField(EntityType<? extends EclipseField> type,Level level){super(type,level);noPhysics=true;}
    private static final EntityDataAccessor<Integer> LOCKED = SynchedEntityData.defineId(EclipseField.class, EntityDataSerializers.INT);
    private long lastRound = -1;
    void begin(HymnBehemoth boss, Vec3 anchor, float yaw, long start){
        moveTo(anchor.x, anchor.y, anchor.z, yaw, 0);
        entityData.set(OWNER,boss.getId());entityData.set(START,start);
        entityData.set(TRACK,boss.aim().subtract(position()).toVector3f());
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){
        b.define(LOCKED,0);b.define(START,0L).define(OWNER,0).define(TRACK,new Vector3f());
        for(var k:LOCKS)b.define(k,new Vector3f());
    }
    private long elapsed() { return Math.max(0L, level().getGameTime() - entityData.get(START)); }
    // Keep the original opening and each complete barrage, including its corona finisher.
    static final class Cycle {
        static final int OPEN = 60;
        static final int PERIOD = 322 - OPEN;
        static long round(long ticks) { return Math.max(0L, ticks - OPEN) / PERIOD; }
        static int frame(long ticks) { return ticks < OPEN ? (int) ticks : OPEN + (int)((ticks - OPEN) % PERIOD); }

        // A full revolution of the authored orbit (0.9 rad/s), inside the fully expanded keyframes.
        static float orbit(long ticks, float partial) {
            if (ticks < 64) return ticks + partial;
            return 64 + (float)((ticks - 64 + partial) % (2 * Math.PI * 20 / .9));
        }
    }
    float age(float partial) { return Cycle.frame(elapsed()) + partial; }
    float orbitAge(float partial) { return Cycle.orbit(elapsed(), partial); }
    boolean hasLock(int index) { return (entityData.get(LOCKED) & (1 << index)) != 0; }
    Vec3 world(Vec3 p){return position().add(p.yRot((float)Math.toRadians(180-getYRot())));}
    Vec3 end(int i,float t){return position().add(new Vec3(entityData.get(t>=80+16*i?LOCKS.get(i):TRACK)));}
    Vec3 origin(int i){
        int c=i%3;double r=(new int[]{204,215,228})[c]/16.,a=ANGLES[i];
        Vec3 p=new Vec3(r*Math.cos(a),0,r*Math.sin(a)).xRot((float)Math.toRadians(-(new int[]{8,-13,15})[c]))
            .zRot((float)Math.toRadians(-(new int[]{-8,7,10})[c]));
        return world(p.add(0,(154+new int[]{0,22,45}[c])/16.,-90/16.));
    }
    @Override public void tick(){
        super.tick();if(!(level() instanceof ServerLevel w))return;
        if (!(w.getEntity(entityData.get(OWNER)) instanceof HymnBehemoth boss) || !boss.isAlive() || !boss.ownsEclipse(this)) {
            discard();
            return;
        }
        long elapsed = elapsed();
        int t = Cycle.frame(elapsed);
        long round = Cycle.round(elapsed);
        if (round != lastRound) { entityData.set(LOCKED, 0); lastRound = round; }
        LivingEntity target=boss.getTarget();
        if(target!=null&&target.isAlive())entityData.set(TRACK,target.position().subtract(position()).toVector3f());
        for(int i=0;i<9;i++){
            int lock=80+16*i,dt=t-lock-20;
            if (t == lock) {
                entityData.set(LOCKS.get(i), new Vector3f(entityData.get(TRACK)));
                entityData.set(LOCKED, entityData.get(LOCKED) | (1 << i));
            }
            if(dt<0||dt>26||!hasLock(i))continue;
            Vec3 p=end(i,t);
            if(dt==0){
                boss.lineDamage(w,origin(i),p,.45,16);boss.blast(w,p,1.5,12);
                w.playSound(null,p.x,p.y,p.z,SoundEvents.BEACON_ACTIVATE,SoundSource.HOSTILE,1,.8f);
            }
            if(i%3==0 && dt<18 && dt%4==0)boss.blast(w,p.add(0,.7,0),2.1,10);
            if(i%3==1 && dt==2)for(int k=0;k<9;k++){
                double a=k*Math.PI*2/9+ANGLES[i];Vec3 d=new Vec3(Math.cos(a),.1,Math.sin(a)).yRot((float)Math.toRadians(180-getYRot()));
                boss.lineDamage(w,p.add(0,.25,0),p.add(d.scale((66+(k%3)*14)/16.)),.28,9);
            }
            if(i%3==2&&dt%3==0)for(int k=0;k<3;k++){
                double s=dt/20.,a=ANGLES[i]+2*Math.PI*k/3;
                Vec3 v=new Vec3(Math.cos(a)*s*5.25,(8+s*87-s*s*56)/16.,Math.sin(a)*s*5.25);
                boss.blast(w,p.add(v.yRot((float)Math.toRadians(180-getYRot()))),1.2,11);
            }
        }
        if(t==283||t==291)boss.blast(w,world(new Vec3(0,.1,-90./16)),6,24);
    }
    @Override public boolean shouldBeSaved(){return false;}
    @Override protected void addAdditionalSaveData(CompoundTag t){}
    @Override protected void readAdditionalSaveData(CompoundTag t){}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(32);}
}
