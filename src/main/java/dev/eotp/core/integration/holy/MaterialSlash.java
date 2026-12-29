package dev.eotp.core.integration.holy;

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
import net.neoforged.fml.ModList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.CollisionContext;
import java.util.*;

public final class MaterialSlash extends Entity implements NoKnockbackProjectile {
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(MaterialSlash.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> CONTACT = SynchedEntityData.defineId(MaterialSlash.class, EntityDataSerializers.BOOLEAN);
    static final MaterialBlade BLADE = MaterialBlade.load();
    private record Victim(LivingEntity entity, MaterialBlade.Contact hit) {}
    private LivingEntity caster;
    private float damage;
    private final Set<Integer> struck = new HashSet<>();
    private int lastFrame = -1;

    public MaterialSlash(EntityType<? extends MaterialSlash> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    void launch(LivingEntity owner, float power) {
        caster = owner;
        damage = power;
        startAt(owner.getEyePosition(), owner.getYRot(), owner.getXRot(), false);
    }

    private void startAt(Vec3 at, float yaw, float pitch, boolean hit) {
        moveTo(at.x, at.y, at.z, yaw, pitch);
        entityData.set(START, level().getGameTime());
        entityData.set(CONTACT, hit);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(START, -1L);
        data.define(CONTACT, false);
    }

    public boolean contact() { return entityData.get(CONTACT); }
    public float frame(float partial) {
        long start = entityData.get(START);
        return start < 0 ? -1 : Math.max(0, (level().getGameTime() - start + partial) * 3);
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        int now=(int)frame(0);
        if (contact()) {
            if (now>=17) discard();
            return;
        }
        if (caster==null || caster.isRemoved() || caster.level()!=server) { discard(); return; }
        for (int f=lastFrame+1; f<=Math.min(now,BLADE.frames-1); f++) {
            var sweep=BLADE.sweep(f,position(),(float)-Math.toRadians(getXRot()),(float)-Math.toRadians(getYRot()));
            if (sweep.bounds!=null && collide(server,sweep)) return;
        }
        lastFrame=now;
        if (now>=BLADE.frames) discard();
    }

    private boolean collide(ServerLevel world,MaterialBlade.Frame sweep) {
        MaterialBlade.Contact wall=null;
        BlockPos wallPos=null;
        var context=CollisionContext.of(caster);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(sweep.bounds.minX-1,sweep.bounds.minY-1,sweep.bounds.minZ-1),
                BlockPos.containing(sweep.bounds.maxX+1,sweep.bounds.maxY+1,sweep.bounds.maxZ+1))) {
            var state=world.getBlockState(pos);
            if (state.isAir()) continue;
            for (AABB local:state.getCollisionShape(world,pos,context).toAabbs()) {
                AABB box=local.move(pos.getX(),pos.getY(),pos.getZ());
                if (!sweep.bounds.intersects(box)) continue;
                var hit=sweep.firstContact(box);
                if (hit!=null && (wall==null || hit.time()<wall.time())) {wall=hit;wallPos=pos.immutable();}
            }
        }
        var victims=new ArrayList<Victim>();
        for (var target:world.getEntitiesOfClass(LivingEntity.class,sweep.bounds)) {
            if (target==caster || !target.isAlive() || target.isSpectator() || struck.contains(target.getId())
                || target.isInvulnerable() || DamageSources.isFriendlyFireBetween(caster,target)
                || (caster instanceof Player p && target instanceof Player q && !p.canHarmPlayer(q))) continue;
            var hit=sweep.firstContact(target.getBoundingBox());
            if(hit!=null && (wall==null || hit.time()<wall.time())) victims.add(new Victim(target,hit));
        }
        victims.sort(Comparator.comparingDouble(v -> v.hit().time()));
        for (var victim:victims) {
            struck.add(victim.entity().getId());
            DamageSources.applyDamage(victim.entity(),damage,VoidContent.TRINITY_MATERIAL.get().getDamageSource(this,caster));
            impact(world,victim.hit().point());
        }
        if(wall==null) return false;
        impact(world,wall.point());
        if(ModList.get().isLoaded("lychee")) SpiritHolystoneContact.applyMaterial(world,wallPos);
        discard();
        return true;
    }

    private void impact(ServerLevel world,Vec3 at) {
        var spark=new MaterialSlash(FuriosoContent.MATERIAL_SLASH.get(),world);
        spark.startAt(at,getYRot(),getXRot(),true);
        world.addFreshEntity(spark);
    }

    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(contact() ? 2 : 10); }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 96*96; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
}
