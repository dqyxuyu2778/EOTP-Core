package dev.eotp.core.integration.holy;

import static dev.eotp.core.integration.holy.FeatherArc.*;

import dev.eotp.core.integration.voidschool.FuriosoContent;
import dev.eotp.core.integration.voidschool.VoidContent;
import io.redspace.ironsspellbooks.api.entity.NoKnockbackProjectile;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import java.util.*;

public final class PinkFeatherFlight extends Entity implements NoKnockbackProjectile {
    public static final int FRAMES = 72, IMPACT_FRAME = 22;
    public static final double SCALE = .014;
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(PinkFeatherFlight.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> IMPACT = SynchedEntityData.defineId(PinkFeatherFlight.class, EntityDataSerializers.BOOLEAN);
    // One cutoff per visual rail also keeps its tail from being drawn beyond a wall.
    private static final List<EntityDataAccessor<Float>> LIMITS = java.util.stream.IntStream.range(0,6)
            .mapToObj(i -> SynchedEntityData.defineId(PinkFeatherFlight.class, EntityDataSerializers.FLOAT)).toList();
    private final Set<Integer> struck = new HashSet<>();
    private LivingEntity caster;
    private float power;
    private double swept;

    public PinkFeatherFlight(EntityType<? extends PinkFeatherFlight> type, Level level) {
        super(type,level);
        noPhysics = true;
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(START,0L); b.define(IMPACT,false);
        for (var limit : LIMITS) b.define(limit,Float.MAX_VALUE);
    }
    void launch(LivingEntity owner, float strength) {
        caster=owner; power=strength;
        setPos(owner.getEyePosition());
        setYRot(owner.getYRot()); setXRot(owner.getXRot());
        entityData.set(START,level().getGameTime());
    }
    public boolean impact() { return entityData.get(IMPACT); }
    public float limit(int rail) { return entityData.get(LIMITS.get(rail)); }
    public double farthestLimit() {
        double farthest=0;
        for(int i=0;i<6;i++) farthest=Math.max(farthest,Math.min(i<2?395:555,limit(i)));
        return farthest;
    }
    public int frame(float partial) {
        long start=entityData.get(START);
        if(start==0 && level().getGameTime()>FRAMES) return FRAMES;
        return Math.max(0,(int)((level().getGameTime()-start+partial)*3))+(impact()?IMPACT_FRAME:0);
    }
    public static double depth(int rail,double x){return FeatherArc.depth(rail,x);}
    public Vec3 local(double x,double y,double z) {
        double yaw=Math.toRadians(getYRot()),pitch=Math.toRadians(getXRot());
        var forward=new Vec3(-Math.sin(yaw)*Math.cos(pitch),-Math.sin(pitch),Math.cos(yaw)*Math.cos(pitch));
        var side=new Vec3(Math.cos(yaw),0,Math.sin(yaw));
        return forward.scale(x*SCALE).add(forward.cross(side).scale(y*SCALE)).add(side.scale(z));
    }
    private Vec3 path(int rail,double x) {
        return position().add(local(x,value(PATH_X[rail],PATH_Y[rail],x),depth(rail,x)));
    }
    @Override public void tick() {
        super.tick();
        if(!(level() instanceof ServerLevel server)) return;
        int frame=frame(0);
        if(frame>=FRAMES) { discard(); return; }
        if(impact()) return;
        if(caster==null || caster.isRemoved() || caster.level()!=level()) {discard();return;}
        double next=value(TIMES,DIST,frame);
        for(int rail=0;rail<6;rail++) {
            double end=Math.min(next,rail<2?395:555);
            for(double x=swept;x<end && limit(rail)>x;) {
                double r=end;
                for(int knot:PATH_X[rail]) if(knot>x) {r=Math.min(r,knot);break;}
                for(int knot:DEPTH_X) if(knot>x) {r=Math.min(r,knot);break;}
                if(collide(server,rail,x,r)) break;
                x=r;
            }
        }
        swept=next;
    }
    private boolean collide(ServerLevel server,int rail,double x,double r) {
        Vec3 a=path(rail,x),b=path(rail,r);
        var wall=server.clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,caster));
        Vec3 end=wall.getLocation(), contact=end;
        boolean stopped=wall.getType()!=HitResult.Type.MISS;
        LivingEntity victim=null;
        double nearest=a.distanceToSqr(end);
        for(var target:server.getEntitiesOfClass(LivingEntity.class,new AABB(a,end).inflate(.1))) {
            if(target==caster || !target.isAlive() || target.isSpectator() || target.isInvulnerable()
                    || DamageSources.isFriendlyFireBetween(caster,target)
                    || (caster instanceof Player p && target instanceof Player q && !p.canHarmPlayer(q))) continue;
            var box=target.getBoundingBox().inflate(.035);
            Vec3 hit=box.contains(a)?a:box.clip(a,end).orElse(null);
            if(hit!=null && a.distanceToSqr(hit)<=nearest) {
                nearest=a.distanceToSqr(hit);contact=hit;victim=target;stopped=true;
            }
        }
        if(!stopped) return false;
        entityData.set(LIMITS.get(rail),(float)lerp(x,r,Math.clamp(a.distanceTo(contact)/a.distanceTo(b),0,1)));
        if (victim == null && wall.getType() == HitResult.Type.BLOCK
                && net.neoforged.fml.ModList.get().isLoaded("lychee")) {
            SpiritHolystoneContact.apply(server, wall.getBlockPos());
        }
        if(victim!=null && struck.add(victim.getId())) {
            GreatTrinity.spiritHit(caster,victim);
            DamageSources.applyDamage(victim,power,VoidContent.PINK_FEATHER_SPELL.get().getDamageSource(this,caster));
            var spark=new PinkFeatherFlight(FuriosoContent.PINK_FEATHER.get(),server);
            spark.setPos(contact);spark.setYRot(getYRot());spark.setXRot(getXRot());
            spark.entityData.set(IMPACT,true);spark.entityData.set(START,server.getGameTime());
            server.addFreshEntity(spark);
        }
        return true;
    }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(10); }
    @Override public boolean shouldRenderAtSqrDistance(double distanceSquared) { return distanceSquared < 96 * 96; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
}
