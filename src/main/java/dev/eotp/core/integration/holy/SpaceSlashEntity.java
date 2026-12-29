package dev.eotp.core.integration.holy;

import dev.eotp.core.integration.voidschool.VoidContent;
import io.redspace.ironsspellbooks.api.entity.NoKnockbackProjectile;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;

public final class SpaceSlashEntity extends Entity implements NoKnockbackProjectile {
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(SpaceSlashEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(SpaceSlashEntity.class, EntityDataSerializers.INT);
    private static final int[] CONTACT = {191, 281, 485};
    private float power;
    private boolean airborneCast;
    private int nextHit;
    private double lastDistance;

    public SpaceSlashEntity(EntityType<? extends SpaceSlashEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(START, Long.MAX_VALUE);
        b.define(OWNER, -1);
    }
    void begin(LivingEntity owner, float power) {
        this.power = power;
        airborneCast = !owner.onGround();
        setPos(owner.position());
        setYRot(owner.getYRot());
        entityData.set(OWNER, owner.getId());
        entityData.set(START, level().getGameTime());
    }
    public LivingEntity caster() {
        return level().getEntity(entityData.get(OWNER)) instanceof LivingEntity actor ? actor : null;
    }
    public double animationFrame(float partial) {
        if (entityData.get(OWNER) < 0) return -1;
        return 3 * (level().getGameTime() - entityData.get(START) + (double)partial);
    }

    public int frame(float partial) {
        return (int)Math.floor(animationFrame(partial));
    }
    public Vec3 along(double distance) {
        return position().add(Vec3.directionFromRotation(0, getYRot()).scale(distance));
    }
    // Blade-tip samples for source frames 181–187, in the local cast basis.
    private static final double[][] TIP = {
            {-.0285,.3238,-1.607}, {2.366,.4315,-2.0271}, {4.7591,.4895,-1.6214},
            {7.0756,.491,-.9828}, {9.0908,.4818,-.1673}, {10.3928,.5057,-.0691}, {11.6825,.5267,.0319}
    };
    private Vec3 local(double forward,double height,double lateral) {
        return along(forward).add(0,height,0).add(Vec3.directionFromRotation(0,getYRot()+90).scale(lateral));
    }
    public Vec3 tip(int frame) {
        var sample=TIP[Math.clamp(frame-181,0,TIP.length-1)];
        return local(sample[0],sample[1],sample[2]);
    }
    public Vec3 burstCenter() { return local(3.7447,.7367,-.2188); }
    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        var owner = caster();
        // Keep airborne effects and hit volumes level with the falling caster.
        if (airborneCast && owner != null && Math.abs(owner.getY() - getY()) < 12) {
            setPos(getX(), owner.getY(), getZ());
        }
        if (owner == null || !owner.isAlive() || owner.isRemoved() || owner.isSpectator() || owner.isPassenger()
                || owner.position().distanceToSqr(along(lastDistance)) > 1.0) {
            discard();
            return;
        }
        int frame = frame(0);
        if (frame < 0) return;
        double next = SpaceSlashTrack.distance(frame);
        if (Math.abs(next-lastDistance) > .00001) {
            Vec3 dest = along(next);
            Vec3 before = owner.position();
            owner.move(MoverType.SELF, new Vec3(dest.x-before.x, 0, dest.z-before.z));
            if (owner instanceof ServerPlayer p) p.connection.teleport(p.getX(),p.getY(),p.getZ(),p.getYRot(),p.getXRot());
            if (owner.position().subtract(dest).horizontalDistanceSqr() > .04) {
                discard();
                return;
            }
            lastDistance = next;
        }
        while (nextHit < CONTACT.length && frame >= CONTACT[nextHit]) {
            strike(server, owner, nextHit++);
        }
        if (frame >= SpaceSlashTrack.FRAMES) discard();
    }
    private void strike(ServerLevel level, LivingEntity actor, int hit) {
        Vec3 a = hit == 0 ? tip(181) : hit == 1 ? along(7.5).add(0,1,0) : burstCenter();
        Vec3 b = hit == 0 ? tip(187) : hit == 1 ? along(10.2).add(0,1,0) : a;
        double radius = hit == 0 ? .9 : hit == 1 ? 1.25 : 4;
        Vec3 axis = b.subtract(a);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,new AABB(a,b).inflate(radius))) {
            if (victim == actor || !victim.isAlive() || victim.isSpectator() || victim.isInvulnerable()
                    || DamageSources.isFriendlyFireBetween(actor,victim)
                    || actor instanceof Player p && victim instanceof Player q && !p.canHarmPlayer(q)) continue;
            var box = victim.getBoundingBox();
            double t = Math.clamp(box.getCenter().subtract(a).dot(axis)/Math.max(.0001,axis.lengthSqr()),0,1);
            Vec3 source = a.add(axis.scale(t));
            Vec3 contact = new Vec3(Math.clamp(source.x,box.minX,box.maxX), Math.clamp(source.y,box.minY,box.maxY),
                    Math.clamp(source.z,box.minZ,box.maxZ));
            if (contact.distanceToSqr(source)>radius*radius || level.clip(new ClipContext(actor.getEyePosition(),contact,
                    ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,actor)).getType()!=HitResult.Type.MISS) continue;
            if (net.neoforged.fml.ModList.get().isLoaded("aether")
                    && SunSpiritIceHit.tryFreeze(level, actor, victim, contact)) continue;
            DamageSources.applyDamage(victim,power*(hit==2 ? 1.5f : 1f),
                    VoidContent.SPACE_SLASH_SPELL.get().getDamageSource(this,actor).setIFrames(0));
        }
    }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(22); }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 96*96; }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
}
