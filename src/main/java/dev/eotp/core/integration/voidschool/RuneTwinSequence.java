package dev.eotp.core.integration.voidschool;

import io.redspace.ironsspellbooks.api.entity.NoKnockbackProjectile;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One tracked marker per cast. The server's synchronized seed determines every blade and slash. */
public final class RuneTwinSequence extends Entity implements NoKnockbackProjectile {
    private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(RuneTwinSequence.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(RuneTwinSequence.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(RuneTwinSequence.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> SEED = SynchedEntityData.defineId(RuneTwinSequence.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(RuneTwinSequence.class, EntityDataSerializers.FLOAT);
    private float power;
    private int nextContact = RuneTwinTimeline.FIRST_CONTACT_INDEX;
    private long cachedSeed;
    private byte[] draws;
    private Vec3 previousCasterPosition;

    public RuneTwinSequence(EntityType<? extends RuneTwinSequence> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CASTER, -1);
        builder.define(TARGET, -1);
        builder.define(START, 0L);
        builder.define(SEED, 0L);
        builder.define(YAW, 0f);
    }

    void begin(ServerPlayer player, LivingEntity victim, float spellPower) {
        setPos(victim.position());
        Vec3 toward = victim.position().subtract(player.position());
        float yaw = toward.horizontalDistanceSqr() < .0001 ? player.getYRot()
                : (float) Math.toDegrees(Math.atan2(-toward.x, toward.z));
        setYRot(yaw);
        entityData.set(YAW, yaw);
        entityData.set(CASTER, player.getId());
        entityData.set(TARGET, victim.getId());
        entityData.set(START, level().getGameTime());
        entityData.set(SEED, player.getRandom().nextLong());
        power = spellPower;
    }

    public LivingEntity caster() { return living(CASTER); }
    public LivingEntity target() { return living(TARGET); }
    public float facingYaw() { return entityData.get(YAW); }

    private LivingEntity living(EntityDataAccessor<Integer> field) {
        Entity entity = level().getEntity(entityData.get(field));
        return entity instanceof LivingEntity living ? living : null;
    }

    public float frame(float partialTick) {
        return RuneTwinTimeline.sourceFrame(level().getGameTime() - entityData.get(START), partialTick);
    }

    public int realm(int strike, boolean left) {
        long seed = entityData.get(SEED);
        if (draws == null || seed != cachedSeed) {
            cachedSeed = seed;
            draws = RuneTwinTimeline.draw(seed);
        }
        return draws[RuneTwinTimeline.drawIndex(strike, left)];
    }

    /** X, Y and Z in the choreography's original Blockbench pixel space. */
    public Vec3 worldPoint(double x, double y, double z) {
        double yaw = Math.toRadians(facingYaw());
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        return position().add((-sin * x - cos * z) / 16, y / 16, (cos * x - sin * z) / 16);
    }

    private boolean positionCaster(ServerPlayer player, int frame) {
        Vec3 point = RuneTwinTimeline.rootAt(frame);
        // Tiny sub-floor offsets in the illustrated poses are absorbed by the bent knees.
        Vec3 goal = worldPoint(point.x, Math.max(0, point.y), point.z);
        Vec3 delta = goal.subtract(player.position());
        BlockPos pos = BlockPos.containing(goal);
        if (delta.lengthSqr() > 196 || !level().isLoaded(pos) || !level().getWorldBorder().isWithinBounds(pos)) return false;
        player.move(MoverType.SELF, delta);
        if (delta.lengthSqr() > .0001)
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        previousCasterPosition = player.position();
        return previousCasterPosition.distanceToSqr(goal) < .81;
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        LivingEntity victim = target();
        if (!(caster() instanceof ServerPlayer player) || !player.isAlive() || player.isRemoved()
                || player.isSpectator() || player.isPassenger() || victim == null || victim.isRemoved()
                || victim.isPassenger() || !FuriosoSequence.canStrike(player, victim)
                || (previousCasterPosition != null && previousCasterPosition.distanceToSqr(player.position()) > 9)) {
            discard();
            return;
        }
        // A different choreography may have started on either actor since this cast began.
        if (!server.getEntitiesOfClass(FuriosoSequence.class, getBoundingBox().inflate(26), other ->
                other.caster() == player || other.target() == player || other.caster() == victim || other.target() == victim).isEmpty()) {
            discard();
            return;
        }
        int frame = (int) frame(0);
        if (!positionCaster(player, frame)) {
            discard();
            return;
        }
        while (nextContact < RuneTwinTimeline.CONTACT.length && RuneTwinTimeline.CONTACT[nextContact] <= frame) {
            int hit = nextContact++;
            Vec3 point = RuneTwinTimeline.contactPoint(hit);
            if (!victim.isAlive() || !victim.getBoundingBox().inflate(.55).contains(worldPoint(point.x, point.y, point.z))
                    || !player.hasLineOfSight(victim)) continue;
            var damage = SpellDamageSource.source(this, player, VoidContent.RUNE_TWIN_SPELL.get()).setIFrames(0);
            float multiplier = hit == RuneTwinTimeline.CONTACT.length - 1 ? 1.8f : .65f;
            DamageSources.applyDamage(victim, power * multiplier, damage);
        }
        if (server.getGameTime() - entityData.get(START) >= RuneTwinTimeline.DURATION_TICKS) discard();
    }

    @Override public boolean shouldRenderAtSqrDistance(double squaredDistance) { return squaredDistance < 128 * 128; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(14, 6, 14); }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
}
