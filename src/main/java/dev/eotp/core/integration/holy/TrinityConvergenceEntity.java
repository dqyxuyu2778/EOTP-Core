package dev.eotp.core.integration.holy;

import dev.eotp.core.integration.voidschool.TrinityImpact;
import dev.eotp.core.integration.voidschool.VoidContent;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import org.joml.Vector3f;

public final class TrinityConvergenceEntity extends Entity {
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(TrinityConvergenceEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(TrinityConvergenceEntity.class,EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> BASE_OFFSET = SynchedEntityData.defineId(TrinityConvergenceEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(TrinityConvergenceEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> FIRED = SynchedEntityData.defineId(TrinityConvergenceEntity.class,EntityDataSerializers.LONG);
    private static final Vec3[] HANDS = readHands();
    private boolean autonomous;
    private static Vec3[] readHands() {
        try (var in = new java.io.DataInputStream(java.util.Objects.requireNonNull(TrinityConvergenceEntity.class.getResourceAsStream("/data/eotp_core/trinity_convergence/hands.bin")))) {
            Vec3[] points = new Vec3[TrinityConvergenceSpell.CHARGE_TICKS + 1];
            for (int i=0;i<points.length;i++) points[i]=new Vec3(in.readFloat(),in.readFloat(),in.readFloat());
            return points;
        } catch(java.io.IOException ex) { throw new java.io.UncheckedIOException(ex); }
    }
    static final double RANGE = 232./16;
    private LivingEntity owner;
    private float power;
    private double excavated;

    public TrinityConvergenceEntity(EntityType<? extends TrinityConvergenceEntity> type,Level level) {
        super(type,level); noPhysics=true;
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(START,0L).define(AIM,new Vector3f(1,0,0)).define(BASE_OFFSET,-17/16f).define(OWNER,-1).define(FIRED,-1L);
    }
    void begin(LivingEntity caster,float strength,boolean autonomous) {
        owner=caster; power=strength; this.autonomous=autonomous; entityData.set(OWNER,caster.getId());
        entityData.set(START,level().getGameTime()); follow(0);
    }
    int casterId() { return entityData.get(OWNER); }
    boolean released() { return entityData.get(FIRED)>=0; }
    void cancelCharge() { if (!released()) discard(); }
    void release() {
        if (isRemoved() || released() || !(level() instanceof ServerLevel world)) return;
        follow(TrinityConvergenceSpell.CHARGE_TICKS);
        entityData.set(FIRED,world.getGameTime());
        Vec3 end = shot(4.88);
        var hit = world.clip(new ClipContext(end,end.add(0,-4,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this));
        if(hit.getType()==HitResult.Type.BLOCK) entityData.set(BASE_OFFSET,(float)(hit.getLocation().y-end.y));
        world.playSound(null,blockPosition(),SoundEvents.BEACON_POWER_SELECT,SoundSource.PLAYERS,1,.65f);
    }
    static double fusedX(double t) {
        if(t<=56) return 7;
        if(t<=64) return 7-(t-56)*.1;
        if(t<=66.4) return 6.2+(t-64)/2.4*.1;
        return 6.3+(Math.min(t,68)-66.4)/1.6*2.7;
    }
    static double fusedY(double t) {
        if(t<=56) return 21;
        if(t<=64) return 21-(t-56)*.3/8;
        if(t<=66.4) return 20.7-(t-64)*.1/2.4;
        return 20.6+(Math.min(t,68)-66.4)*.4/1.6;
    }
    private void follow(int tick) {
        Vec3 hand=HANDS[Math.clamp(tick,0,HANDS.length-1)];
        Vec3 direction=owner.getLookAngle().normalize();
        Vec3 palm=owner.position().add(hand.scale(owner.getScale()).yRot((float)-Math.toRadians(owner.yBodyRot)))
                .add(0,owner.getEyeHeight()-owner.getEyeHeight(Pose.STANDING),0);
        Vec3 up=Vec3.directionFromRotation(owner.getXRot()-90,owner.getYRot());
        setPos(palm.subtract(direction.scale(fusedX(tick)/16)).subtract(up.scale((fusedY(tick)-21)/16)));
        entityData.set(AIM,direction.toVector3f());
    }
    Vec3 aim() {return new Vec3(entityData.get(AIM));}
    float age(float partial) {
        return released() ? TrinityConvergenceSpell.CHARGE_TICKS+level().getGameTime()-entityData.get(FIRED)+partial
                : Math.min(TrinityConvergenceSpell.CHARGE_TICKS,level().getGameTime()-entityData.get(START)+partial);
    }
    Vec3 impactOffset() {return aim().scale(RANGE).add(0,entityData.get(BASE_OFFSET),0);}
    // Sample the authored fused-ball path in model pixels.
    private static final double[] TIME={3.4,3.55,3.68,3.86,4.16,4.45,4.70,4.88};
    private static final double[] X={9,16,28,54,113,170,211,232};
    private Vec3 shot(double sec) {
        int i=1;
        while(i<TIME.length-1 && sec>TIME[i]) i++;
        double f=Math.clamp((sec-TIME[i-1])/(TIME[i]-TIME[i-1]),0,1);
        return position().add(aim().scale((X[i-1]+(X[i]-X[i-1])*f)/16));
    }
    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world)) return;
        int t=(int)age(0);
        if(owner==null || t>=TrinityConvergenceSpell.EFFECT_TICKS) { discard(); return; }
        if(!released()) {
            if(!owner.isAlive() || owner.level()!=world) {discard();return;}
            follow(t);
            if(autonomous && t>=TrinityConvergenceSpell.CHARGE_TICKS) release();
            if(!released()) return;
        }
        if(t>=68 && t<=98) {
            Vec3 a=shot((t-1)/20.), b=shot(t/20.);
            erase(world,b,1.05,0);
            for(var target:world.getEntitiesOfClass(LivingEntity.class,new AABB(a,b).inflate(.65),e->TrinityImpact.canHit(owner,e))) {
                if(target.getBoundingBox().inflate(.65).contains(b)||target.getBoundingBox().inflate(.65).clip(a,b).isPresent())
                    hurt(target,power);
            }
        }
        if(t<98)return;
        double elapsed=t/20.-4.88;
        Vec3 center=position().add(impactOffset());
        if(t==98) world.playSound(null,BlockPos.containing(center),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.PLAYERS,2,.58f);
        double radius=ConvergenceWave.radius(elapsed);
        if(radius>excavated+.20 || (t==164 && radius>excavated)) {
            erase(world,center,radius,excavated);
            excavated=radius;
        }
        if(t%10!=0 || radius<.25)return;
        var area=new AABB(center,center).inflate(radius);
        for(var target:world.getEntitiesOfClass(LivingEntity.class,area,e->TrinityImpact.canHit(owner,e))) {
            Vec3 d=target.getBoundingBox().getCenter().subtract(center);
            if(d.lengthSqr()<=radius*radius) {
                target.push(-d.x*.025,Math.clamp(-d.y*.022,-.26,.26),-d.z*.025);
                hurt(target,power*.65f);
            }
        }
    }
    private void hurt(LivingEntity target,float amount) {
        DamageSources.applyDamage(target,amount,VoidContent.TRINITY_CONVERGENCE.get().getDamageSource(this,owner));
    }
    private void erase(ServerLevel world,Vec3 center,double r,double inner) {
        if (!(owner instanceof Player player) || !player.mayBuild()) return;
        for(BlockPos pos:BlockPos.betweenClosed(BlockPos.containing(center.add(-r,-r,-r)),BlockPos.containing(center.add(r,r,r)))) {
            double dist=pos.getCenter().distanceToSqr(center);
            if(dist>r*r || (inner>0 && dist<=inner*inner) || !world.hasChunkAt(pos) || !world.mayInteract(player,pos)) continue;
            var state=world.getBlockState(pos);
            if (state.isAir() || state.getDestroySpeed(world,pos)<0) continue;
            var event=new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(world,pos.immutable(),state,player);
            if (!net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event).isCanceled())
                world.destroyBlock(pos,false,owner);
        }
    }
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(26,70,26);}
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<160*160;}
    @Override public boolean shouldBeSaved(){return false;}
    @Override protected void readAdditionalSaveData(CompoundTag data){}
    @Override protected void addAdditionalSaveData(CompoundTag data){}
}
