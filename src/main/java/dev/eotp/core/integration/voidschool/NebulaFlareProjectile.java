package dev.eotp.core.integration.voidschool;

import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.spells.AbstractMagicProjectile;
import io.redspace.ironsspellbooks.entity.spells.AbstractShieldEntity;
import io.redspace.ironsspellbooks.entity.spells.ShieldPart;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

import static dev.eotp.core.integration.voidschool.NebulaFlareFlight.*;

/** Iron projectile with a single server-side collision result, independent of scroll or turret origin. */
public final class NebulaFlareProjectile extends AbstractMagicProjectile {
    private static final ResourceLocation PORT = ResourceLocation.parse("mmcr_extra:mmcr_spell_output");
    private static final EntityDataAccessor<Byte> VARIANT =
            SynchedEntityData.defineId(NebulaFlareProjectile.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Optional<BlockPos>> CONTACT =
            SynchedEntityData.defineId(NebulaFlareProjectile.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Direction> FACE =
            SynchedEntityData.defineId(NebulaFlareProjectile.class, EntityDataSerializers.DIRECTION);
    // Installed by the renderer's client-only registrar. Common code has no renderer class reference.
    private static volatile Consumer<NebulaFlareProjectile> clientImpact = projectile -> {};
    public static void setImpactHandler(Consumer<NebulaFlareProjectile> handler) {
        clientImpact = Objects.requireNonNull(handler);
    }

    private boolean resolved;
    private boolean shielded;

    public NebulaFlareProjectile(EntityType<? extends NebulaFlareProjectile> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, (byte) 0);
        builder.define(CONTACT, Optional.empty());
        builder.define(FACE, Direction.UP);
    }
    @Override public void writeSpawnData(RegistryFriendlyByteBuf out) {
        super.writeSpawnData(out);
        out.writeVarInt(Math.clamp(tickCount, 0, MAX_AGE));
    }

    @Override public void readSpawnData(RegistryFriendlyByteBuf in) {
        super.readSpawnData(in);
        tickCount = Math.clamp(in.readVarInt(), 0, MAX_AGE);
    }

    public boolean converted() { return entityData.get(CONTACT).isPresent(); }
    public BlockPos contactBlock() { return entityData.get(CONTACT).orElse(null); }
    public Direction contactFace() { return converted() ? entityData.get(FACE) : null; }
    public int variant() { return entityData.get(VARIANT); }
    @Override public float getSpeed() { return speed(variant()); }
    @Override public float getHitDetectionInflation() { return SIZE * .5f; }
    @Override public Optional<Holder<SoundEvent>> getImpactSound() { return Optional.of(SoundRegistry.ARCANE_IMPACT); }
    @Override public void trailParticles() { /* Rendered from the tracked flight on the client. */ }

    void launch(ServerLevel world, LivingEntity caster, CastSource source, float strength, LivingEntity target) {
        setOwner(caster);
        entityData.set(VARIANT, (byte) roll(world.random));
        setDamage(power(strength, variant()));
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 center = caster.getEyePosition();
        if (source == CastSource.COMMAND && caster instanceof FakePlayer) {
            var port = portBehind(caster.position(), look);
            if (NebulaFlareConversion.loaded(world, port)
                    && PORT.equals(BuiltInRegistries.BLOCK.getKey(world.getBlockState(port).getBlock())))
                center = muzzle(port, look);
        }
        setPos(bottom(center));
        // Never let ambient enemies spoil a material shot. Both casters use the same check.
        if (materialInSight(world, center, look)) {
            shoot(look);
            return;
        }
        if (!validEnemy(caster, target)) {
            // A homing projectile can acquire a nearby visible enemy without a manual lock.
            // Query once at launch, never select a replacement each tick.
            final Vec3 origin = center;
            var query = TargetingConditions.forCombat().range(SENSE_RADIUS).selector(e ->
                    validEnemy(caster, e) && visible(world, origin, e.getBoundingBox().getCenter()));
            target = world.getNearestEntity(LivingEntity.class, query, caster, center.x, center.y, center.z,
                    getBoundingBox().inflate(SENSE_RADIUS));
        }
        if (target != null && validEnemy(caster, target)) {
            setHomingTarget(target);
            shoot(fan(look, world.random));
        } else shoot(look);
    }

    private boolean materialInSight(ServerLevel world, Vec3 start, Vec3 look) {
        // Stop as soon as a collider is found. No look-ahead into unloaded chunks.
        Vec3 last = start;
        for (int distance = 8; distance <= 32; distance += 8) {
            Vec3 next = start.add(look.scale(distance));
            if (!loadedPath(world, last, next)) return true;
            var hit = clip(world, last, next);
            if (hit.getType() == HitResult.Type.BLOCK)
                return NebulaFlareConversion.matches(world.getBlockState(hit.getBlockPos()));
            last = next;
        }
        return false;
    }

    private static boolean loadedPath(ServerLevel world, Vec3 start, Vec3 end) {
        int x0 = net.minecraft.util.Mth.floor(start.x) >> 4;
        int z0 = net.minecraft.util.Mth.floor(start.z) >> 4;
        int x1 = net.minecraft.util.Mth.floor(end.x) >> 4;
        int z1 = net.minecraft.util.Mth.floor(end.z) >> 4;
        for (int x=Math.min(x0,x1); x<=Math.max(x0,x1); x++)
            for (int z=Math.min(z0,z1); z<=Math.max(z0,z1); z++)
                if (!world.getChunkSource().hasChunk(x,z)) return false;
        return true;
    }

    private boolean visible(ServerLevel world, Vec3 start, Vec3 end) {
        return loadedPath(world, start, end) && clip(world, start, end).getType() == HitResult.Type.MISS;
    }

    static boolean validEnemy(LivingEntity caster, LivingEntity target) {
        return target instanceof Enemy && target != caster && target.level() == caster.level()
                && target.isAlive() && !target.isSpectator() && !target.isInvulnerable()
                && !target.isAlliedTo(caster) && !caster.isAlliedTo(target)
                && !DamageSources.isFriendlyFireBetween(caster, target);
    }

    @Override public void tick() {
        if (!level().isClientSide() && (tickCount > MAX_AGE
                || !(getOwner() instanceof LivingEntity caster)
                || !caster.isAlive() || caster.level() != level() || caster.isSpectator())) {
            discard();
            return;
        }
        super.tick();
    }

    @Override protected void handleEntityHoming() {
        if (level().isClientSide() || tickCount <= 1) return;
        if (getHomingTarget() instanceof LivingEntity living && getOwner() instanceof LivingEntity caster
                && !validEnemy(caster, living)) {
            stopEntityHoming();
            setDeltaMovement(getDeltaMovement().normalize().scale(getSpeed()));
            return;
        }
        super.handleEntityHoming();
    }

    @Override protected Vec3 homeTowards(Vec3 target, float strength) {
        Vec3 result = guide(getDeltaMovement(), target.subtract(getBoundingBox().getCenter()), variant());
        setDeltaMovement(result);
        return result;
    }

    @Override public void travel() {
        if (!resolved && !isRemoved()) super.travel();
    }

    private static LivingEntity living(Entity e) {
        if (e instanceof PartEntity<?> part) e = part.getParent();
        return e instanceof LivingEntity victim ? victim : null;
    }

    @Override protected boolean canHitEntity(Entity e) {
        if (resolved || !super.canHitEntity(e)) return false;
        if (e instanceof AbstractShieldEntity || e instanceof ShieldPart) return true;
        return getOwner() instanceof LivingEntity caster && validEnemy(caster, living(e));
    }

    @Override public void handleHitDetection() {
        if (!(level() instanceof ServerLevel world) || resolved || isRemoved()) return;
        Vec3 start = getBoundingBox().getCenter();
        Vec3 end = start.add(getDeltaMovement());
        if (!loadedPath(world, start, end)) {
            discard();
            return;
        }
        BlockHitResult wall = clip(world, start, end);
        // Iron expects (clipped end, start) here. Its sorted results include multipart hitboxes.
        for (HitResult hit : raycastForEntitiesAlongPath(wall.getLocation(), start)) {
            if (hit instanceof EntityHitResult && accept(hit)) return;
        }
        if (wall.getType() == HitResult.Type.BLOCK) accept(wall);
    }

    private boolean accept(HitResult hit) {
        var event = NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(this, hit));
        if (isRemoved()) return true;
        if (event.isCanceled()) return false;
        onHit(hit);
        return true;
    }

    private BlockHitResult clip(ServerLevel level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
    }

    @Override protected void onHit(HitResult hit) {
        if (isRemoved() || resolved || hit.getType() == HitResult.Type.MISS) return;
        resolved = true;
        super.onHit(hit);
        discard();
    }

    @Override protected void onHitEntity(EntityHitResult hit) {
        shielded = hit.getEntity() instanceof AbstractShieldEntity || hit.getEntity() instanceof ShieldPart;
        super.onHitEntity(hit);
        if (!shielded && !isRemoved()) burst(hit.getLocation(), living(hit.getEntity()));
    }

    @Override protected void onHitBlock(BlockHitResult hit) {
        if (shielded) return;
        super.onHitBlock(hit);
        if (isRemoved()) return;
        if (level() instanceof ServerLevel world && getOwner() instanceof ServerPlayer actor
                && NebulaFlareConversion.convert(world, actor, hit)) {
            entityData.set(CONTACT, Optional.of(hit.getBlockPos().immutable()));
            entityData.set(FACE, hit.getDirection());
        }
        var contact = hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(.02));
        burst(contact, null);
    }

    private void burst(Vec3 point, LivingEntity direct) {
        if (!(level() instanceof ServerLevel world) || !(getOwner() instanceof LivingEntity caster)
                || !Float.isFinite(getDamage()) || getDamage() <= 0) return;
        if (direct != null && validEnemy(caster, direct)) damage(caster, direct);
        for (var victim : world.getEntitiesOfClass(LivingEntity.class, new AABB(point, point).inflate(BURST_RADIUS),
                e -> e != direct && validEnemy(caster, e)
                        && e.getBoundingBox().distanceToSqr(point) <= BURST_RADIUS * BURST_RADIUS)) {
            if (visible(world, point, victim.getBoundingBox().getCenter()))
                damage(caster, victim);
        }
    }

    private void damage(LivingEntity caster, LivingEntity victim) {
        var source = VoidContent.NEBULA_FLARE_SPELL.get().getDamageSource(this, caster);
        DamageSources.applyDamage(victim, getDamage(), source);
    }

    @Override public void impactParticles(double x, double y, double z) {
        if (level() instanceof ServerLevel server) {
            setPos(bottom(new Vec3(x, y, z)));
            server.getChunkSource().broadcast(this, new ClientboundTeleportEntityPacket(this));
            // Instant removal can precede the next tracker update. Send both contact values first.
            if (converted()) server.getChunkSource().broadcast(this, new ClientboundSetEntityDataPacket(getId(),
                    List.of(SynchedEntityData.DataValue.create(CONTACT, entityData.get(CONTACT)),
                            SynchedEntityData.DataValue.create(FACE, entityData.get(FACE)))));
            server.broadcastEntityEvent(this, (byte) (converted() ? 4 : 3));
        }
    }

    @Override public void handleEntityEvent(byte event) {
        if ((event == 3 || event == 4) && level().isClientSide()) clientImpact.accept(this);
        else super.handleEntityEvent(event);
    }
}
