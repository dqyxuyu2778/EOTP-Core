package dev.eotp.core.integration.holy;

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
import java.io.*;
import java.util.Objects;

public final class SoulOrb extends Entity implements NoKnockbackProjectile {
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(SoulOrb.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> HOOK = SynchedEntityData.defineId(SoulOrb.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> VOLLEY=SynchedEntityData.defineId(SoulOrb.class,EntityDataSerializers.BOOLEAN);
    boolean fromBehemoth(){return entityData.get(VOLLEY);}
    Vec3 displayOffset(float frame) {
        Vec3[] path=PATH[hook()?1:0];
        double f=Math.clamp((double)frame,40,path.length-1);
        int i=(int)f;
        Vec3 q=path[i].lerp(path[Math.min(i+1,path.length-1)],f-i);
        return offset(q.x,q.y,q.z);
    }
    private static final Vec3[][] PATH = loadPath();
    static final double SCALE = .32;
    private LivingEntity caster;
    private float damage;
    private LivingEntity seekerTarget;
    boolean retaliation;
    void seek(LivingEntity target) { seekerTarget=target; }
    // The behemoth fires the released orb. Its first four blocks steer, then it coasts.
    private Vec3 volleyHeading;
    private double guidedDistance;
    void startVolley(LivingEntity target,Vec3 muzzle,Vec3 direction) {
        entityData.set(VOLLEY,true);
        seekerTarget=target;volleyHeading=direction.normalize();
        Vec3 center=offset(PATH[hook()?1:0][40].x,PATH[hook()?1:0][40].y,0);
        setPos(muzzle.subtract(center));
        entityData.set(START,level().getGameTime()-13);
    }
    private int checkedFrame = 40;

    public SoulOrb(EntityType<? extends SoulOrb> type, Level level) { super(type, level); noPhysics = true; }

    private static Vec3[][] loadPath() {
        try (var in = new DataInputStream(Objects.requireNonNull(SoulOrb.class.getResourceAsStream("/data/eotp_core/trinity_soul/path.bin")))) {
            if (in.readInt() != 0x534f5031) throw new IOException("Invalid soul orb path");
            Vec3[][] paths = new Vec3[2][];
            for (int n = 0; n < paths.length; n++) {
                paths[n] = new Vec3[in.readUnsignedByte()];
                for (int i=0; i<paths[n].length; i++) paths[n][i] = new Vec3(in.readFloat(), in.readFloat(), 0);
            }
            return paths;
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    void launch(LivingEntity owner, float power, boolean hook) {
        caster = owner;
        damage = power;
        entityData.set(HOOK, hook);
        Vec3 eye = owner.getEyePosition();
        Vec3 muzzle = eye.add(new Vec3(hook ? -.38 : .38, -.18, .65)
                .xRot((float)-Math.toRadians(owner.getXRot())).yRot((float)-Math.toRadians(owner.getYRot())));
        var obstruction = level().clip(new ClipContext(eye, muzzle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        if (obstruction.getType() == HitResult.Type.BLOCK) muzzle = eye;
        moveTo(muzzle.x, muzzle.y, muzzle.z, owner.getYRot(), owner.getXRot());
        entityData.set(START, level().getGameTime());
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(START, -1L);
        data.define(HOOK, false);
        data.define(VOLLEY,false);
    }
    boolean hook() { return entityData.get(HOOK); }
    float frame(float partial) {
        long start = entityData.get(START);
        return start < 0 ? -1 : Math.max(0, (level().getGameTime() - start + partial) * 3);
    }
    // Project the original two motion planes into the caster's aim frame.
    Vec3 offset(double x, double y, double z) {
        Vec3 local = hook() ? new Vec3(x, z, y) : new Vec3(z, y, x);
        return local.scale(SCALE).xRot((float)-Math.toRadians(getXRot())).yRot((float)-Math.toRadians(getYRot()));
    }
    private Vec3 worldPoint(Vec3 v) { return position().add(offset(v.x, v.y, v.z)); }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (caster == null || caster.isRemoved() || caster.level() != server) { discard(); return; }
        Vec3[] track = PATH[hook() ? 1 : 0];
        int now = (int)frame(0);
        for (int f = checkedFrame + 1; f <= Math.min(now, track.length - 1); f++) {
            Vec3 from=worldPoint(track[f-1]), to=worldPoint(track[f]);
            if (volleyHeading!=null) {
                double length=to.distanceTo(from);
                if (length>1.e-8) {
                    double guide=Math.min(length,Math.max(0,4-guidedDistance));
                    if(guide>0&&seekerTarget!=null&&seekerTarget.level()==server&&AetherArtEntity.eligible(caster,seekerTarget)) {
                        Vec3 aim=seekerTarget.getBoundingBox().getCenter().subtract(from).normalize();
                        volleyHeading=volleyHeading.lerp(aim,Math.min(1,(guidedDistance+guide))).normalize();
                    }
                    guidedDistance+=guide;
                    Vec3 desired=from.add(volleyHeading.scale(length));
                    setPos(position().add(desired.subtract(to)));to=desired;
                }
            } else if (seekerTarget!=null && seekerTarget.level()==server && AetherArtEntity.eligible(caster,seekerTarget)) {
                Vec3 delta=to.subtract(from), aim=seekerTarget.getBoundingBox().getCenter().subtract(from);
                if (aim.lengthSqr()>1e-8 && delta.lengthSqr()>1e-8) {
                    Vec3 desired=from.add(aim.normalize().scale(Math.min(aim.length(),delta.length())));
                    setPos(position().add(desired.subtract(to)));
                    to=desired;
                }
            }
            if (collide(server, from, to)) { discard(); return; }
            checkedFrame = f;
        }
        if (now >= track.length) discard();
    }

    private boolean collide(ServerLevel server, Vec3 start, Vec3 end) {
        var wall = server.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 limit = wall.getLocation();
        LivingEntity nearest = null;
        double distance = wall.getType() == HitResult.Type.BLOCK ? start.distanceToSqr(limit) : Double.POSITIVE_INFINITY;
        for (var victim : server.getEntitiesOfClass(LivingEntity.class, new AABB(start, limit).inflate(.14))) {
            if (victim == caster || !victim.isAlive() || victim.isSpectator() || victim.isInvulnerable()
                    || DamageSources.isFriendlyFireBetween(caster, victim)
                    || (caster instanceof Player p && victim instanceof Player q && !p.canHarmPlayer(q))) continue;
            var bounds = victim.getBoundingBox().inflate(.14);
            Vec3 hit = bounds.contains(start) ? start : bounds.clip(start, limit).orElse(null);
            if (hit != null && start.distanceToSqr(hit) < distance) {
                nearest = victim;
                distance = start.distanceToSqr(hit);
            }
        }
        if (nearest != null) {
            DamageSources.applyDamage(nearest, damage, VoidContent.TRINITY_SOUL.get().getDamageSource(this, caster));
            return true;
        }
        if (wall.getType() != HitResult.Type.BLOCK) return false;
        if (net.neoforged.fml.ModList.get().isLoaded("lychee")) {
            SpiritHolystoneContact.applySoul(server, wall.getBlockPos());
        }
        return true;
    }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(13); }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 96 * 96; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
}
