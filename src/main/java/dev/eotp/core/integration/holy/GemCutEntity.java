package dev.eotp.core.integration.holy;

import dev.eotp.core.integration.voidschool.VoidContent;
import io.redspace.ironsspellbooks.api.entity.NoKnockbackProjectile;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

public final class GemCutEntity extends Entity implements NoKnockbackProjectile {
    public static final int FRAMES = 46;
    // First fully open crystal face of each stroke in the approved 60 fps animation.
    private static final int[] IMPACT = {5, 16, 27};
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(GemCutEntity.class, EntityDataSerializers.LONG);
    private LivingEntity caster;
    private Vec3 castEye;
    private Vec3 aim;
    private float damage;
    private int nextHit;

    public GemCutEntity(EntityType<? extends GemCutEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(START, 0L); }

    void begin(LivingEntity owner, float damage) {
        caster = owner;
        this.damage = damage;
        castEye = owner.getEyePosition();
        aim = owner.getLookAngle().normalize();
        var block = level().clip(new ClipContext(castEye, castEye.add(aim.scale(2.35)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        double distance = Math.max(0, castEye.distanceTo(block.getLocation()) - .05);
        setPos(castEye.add(aim.scale(distance)).add(0,-.25,0));
        setYRot(owner.getYRot());
        setXRot(owner.getXRot());
        entityData.set(START, level().getGameTime());
    }

    public int frame(float partial) {
        return Math.max(0,(int)Math.floor((level().getGameTime()-entityData.get(START)+partial)*3));
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (caster == null || !caster.isAlive() || caster.isSpectator() || caster.level()!=server) {
            discard();
            return;
        }
        int now = frame(0);
        while (nextHit < IMPACT.length && now >= IMPACT[nextHit]) {
            strike(server, nextHit++);
        }
        if (now >= FRAMES) discard();
    }

    private void strike(ServerLevel level, int stroke) {
        var center = position();
        level.playSound(null, getX(),getY(),getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS,
                .65f, 1.15f + .13f*stroke);
        level.playSound(null, getX(),getY(),getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                .55f, 1.2f + .18f*stroke);
        var area = new AABB(center,center).inflate(2);
        for (var target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target==caster || !target.isAlive() || target.isSpectator() || target.isInvulnerable()
                    || DamageSources.isFriendlyFireBetween(caster,target)
                    || (caster instanceof Player p && target instanceof Player q && !p.canHarmPlayer(q))) continue;
            // Evaluate the nearest point on the hitbox so tall and broad targets can be struck at their edge.
            var box = target.getBoundingBox();
            Vec3 contact = new Vec3(Math.clamp(center.x,box.minX,box.maxX),
                    Math.clamp(center.y,box.minY,box.maxY),Math.clamp(center.z,box.minZ,box.maxZ));
            if (contact.distanceToSqr(center)>3.24 || contact.subtract(castEye).dot(aim)<0) continue;
            if (level.clip(new ClipContext(castEye,contact,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,caster))
                    .getType()!=HitResult.Type.MISS) continue;
            DamageSources.applyDamage(target,damage,VoidContent.GEM_CUT_SPELL.get().getDamageSource(this,caster).setIFrames(0));
        }
    }

    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(3); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d<96*96; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
}
