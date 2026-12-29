package dev.eotp.core.integration.voidschool;

import io.redspace.ironsspellbooks.api.entity.NoKnockbackProjectile;

import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** One server-authoritative performance. Local X is forward, Y up and Z the performer's right. */
public final class FuriosoSequence extends Entity implements NoKnockbackProjectile {
    private static final EntityDataAccessor<Integer> STAGE=SynchedEntityData.defineId(FuriosoSequence.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CASTER=SynchedEntityData.defineId(FuriosoSequence.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET=SynchedEntityData.defineId(FuriosoSequence.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(FuriosoSequence.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> FACING=SynchedEntityData.defineId(FuriosoSequence.class,EntityDataSerializers.FLOAT);
    private FuriosoTrack track;
    private float power;
    private int nextHit;

    public FuriosoSequence(EntityType<? extends FuriosoSequence> type, Level level) {
        super(type,level);
        noPhysics=true;
        noCulling=true;
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(STAGE,0); b.define(CASTER,-1); b.define(TARGET,-1); b.define(START,0L); b.define(FACING,0f);
    }
    void begin(ServerPlayer player,LivingEntity victim,float spellPower,int stage) {
        track=FuriosoTrack.load(player.serverLevel());
        power=spellPower;
        entityData.set(STAGE,stage);
        int first=FuriosoStages.start(stage);
        while (nextHit < track.hits().size() && track.hits().get(nextHit).frame() < first) nextHit++;
        Vec3 entry=track.root().get(first);
        Vec3 fromTarget=player.position().subtract(victim.position());
        float yaw=fromTarget.horizontalDistanceSqr()<.001 ? player.getYRot() :
                (float)Math.toDegrees(Math.atan2(-fromTarget.x,fromTarget.z)-Math.atan2(entry.z,entry.x));
        setPos(victim.position());
        setYRot(yaw);
        entityData.set(FACING,yaw);
        entityData.set(START,level().getGameTime());
        entityData.set(CASTER,player.getId());
        entityData.set(TARGET,victim.getId());
    }
    private LivingEntity actor(EntityDataAccessor<Integer> key) {
        var entity=level().getEntity(entityData.get(key));
        return entity instanceof LivingEntity living ? living : null;
    }
    public LivingEntity caster(){return actor(CASTER);}
    public LivingEntity target(){return actor(TARGET);}
    public float facingYaw(){return entityData.get(FACING);}
    private int stage() { return entityData.get(STAGE); }
    public int frame(float partialTick) {
        int stage=stage();
        double elapsed=Math.max(0,level().getGameTime()-entityData.get(START)+partialTick);
        return Math.min(FuriosoStages.end(stage)-1,FuriosoStages.start(stage)+Mth.floor(elapsed*3));
    }

    float effectFrame(float partialTick) {
        int stage = stage();
        double elapsed = Math.max(0.0, level().getGameTime() - entityData.get(START) + (double) partialTick);
        return (float) Math.min(FuriosoStages.end(stage) - 1, FuriosoStages.start(stage) + elapsed * 3.0);
    }
    public Vec3 worldPoint(double x,double y,double z){return blockPoint(new Vec3(x/16.,y/16.,z/16.));}
    private Vec3 blockPoint(Vec3 local) {
        double yaw=Math.toRadians(facingYaw()),sn=Math.sin(yaw),cs=Math.cos(yaw);
        return position().add(-sn*local.x-cs*local.z,local.y,cs*local.x-sn*local.z);
    }
    static boolean canStrike(ServerPlayer player,LivingEntity target) {
        return target!=player && target.isAlive() && !target.isSpectator() && !target.isInvulnerable()
                && !DamageSources.isFriendlyFireBetween(player,target)
                && (!(target instanceof ServerPlayer other) || player.canHarmPlayer(other));
    }


    boolean ready(ServerPlayer player) {
        return !isRemoved() && player.level()==level() && player==caster() && !player.isRemoved()
                && player.isAlive() && !player.isSpectator() && !player.isPassenger();
    }

    private boolean positionActor(LivingEntity actor,Vec3 destination) {
        Vec3 delta=destination.subtract(actor.position());
        if(delta.lengthSqr()>196 || !level().getWorldBorder().isWithinBounds(net.minecraft.core.BlockPos.containing(destination)))return false;
        actor.move(MoverType.SELF,delta);
        actor.setDeltaMovement(Vec3.ZERO);
        actor.fallDistance=0;
        if(actor instanceof ServerPlayer p && delta.lengthSqr()>.001)
            p.connection.teleport(p.getX(),p.getY(),p.getZ(),p.getYRot(),p.getXRot());
        return destination.distanceToSqr(actor.position())<1;
    }
    @Override public void tick() {
        super.tick();
        if(!(level() instanceof ServerLevel server))return;
        var owner=caster();
        if(track==null || !(owner instanceof ServerPlayer player) || !ready(player)) {discard();return;}
        int frame=frame(0);
        if(!positionActor(player,blockPoint(track.root().get(frame)))){discard();return;}
        var victim=target();
        boolean live=victim!=null && canStrike(player,victim) && !victim.isPassenger();
        // Fixed targets such as MmmMmmMmmMmm's dummy require a supporting block.
        // Respect their native pushability while still applying every scheduled hit.
        if(live && victim.isPushable() && !positionActor(victim,blockPoint(track.target().get(frame)))){discard();return;}
        var events=track.hits();
        while(nextHit<events.size() && events.get(nextHit).frame()<=frame) {
            var hit=events.get(nextHit++);
            if(!live || !victim.isAlive() || !player.hasLineOfSight(victim))continue;
            float factor=switch(hit.kind()) {
                case "rupture" -> 2.5f;
                case "ignis","anchor","hammer" -> 1.4f;
                case "bite" -> .6f;
                default -> 1f;
            };
            var damage=SpellDamageSource.source(this,player,VoidContent.FURIOSO_SPELL.get()).setIFrames(0);
            DamageSources.applyDamage(victim,power*factor,damage);
        }
        if ((level().getGameTime()-entityData.get(START))*3 >= FuriosoStages.end(stage())-FuriosoStages.start(stage())) discard();
    }
    // The marker is 0.1 blocks wide, but the animated fighter and rift fill the stage.
    @Override public boolean shouldRenderAtSqrDistance(double squaredDistance) {
        return squaredDistance < 128.0 * 128.0;
    }
    @Override public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(12, 8, 12);
    }
    @Override public boolean shouldBeSaved(){return false;}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
}
