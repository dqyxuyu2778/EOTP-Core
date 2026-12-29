package dev.eotp.core.integration.voidschool;

import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

/** Server-owned, stationary field. A single tracked entity represents all ten strikes. */
public final class StarfallImpact extends Entity {
    private static final EntityDataAccessor<Integer> CASTER=SynchedEntityData.defineId(StarfallImpact.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(StarfallImpact.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> HEADING=SynchedEntityData.defineId(StarfallImpact.class,EntityDataSerializers.FLOAT);
    private ServerPlayer owner;
    private AABB broadPhase;
    private double cos,sin;
    private float damage;
    public StarfallImpact(EntityType<? extends StarfallImpact> type, Level world) {
        super(type,world);
        noPhysics=true;
        setNoGravity(true);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(CASTER,-1).define(START,-1L).define(HEADING,0f);
    }
    static void strike(ServerLevel world, ServerPlayer owner, Vec3 center, float heading,float damage) {
        var field=new StarfallImpact(VoidArsenalContent.STARFALL.get(),world);
        field.owner=owner;
        field.setPos(center);
        field.entityData.set(CASTER,owner.getId());
        field.entityData.set(START,world.getGameTime());
        field.entityData.set(HEADING,heading);
        field.damage=damage;
        field.cos=Math.cos(Math.toRadians(heading));
        field.sin=Math.sin(Math.toRadians(heading));
        double x=StarfallTiming.halfX(field.cos,field.sin);
        double z=StarfallTiming.halfZ(field.cos,field.sin);
        field.broadPhase=new AABB(center.add(-x,-9,-z),center.add(x,32,z));
        if (world.addFreshEntity(field)) {
            world.playSound(null,center.x,center.y,center.z,VoidArsenalContent.STARFALL_HIT.get(),
                    net.minecraft.sounds.SoundSource.PLAYERS,3f,1f);
        }
    }
    public int casterId(){return entityData.get(CASTER);}
    public float heading(){return entityData.get(HEADING);}
    public float age(float partial) {
        long start=entityData.get(START);
        return start<0?0:Math.max(0,level().getGameTime()-start+partial);
    }
    @Override public void tick() {
        super.tick();
        if(!(level() instanceof ServerLevel server)) return;
        if (owner==null || !owner.isAlive() || owner.isSpectator() || owner.level()!=server
                || owner.hasDisconnected() || tickCount>StarfallTiming.DURATION) {
            discard();return;
        }
        if (StarfallTiming.pulse(tickCount-1)) {
            for (LivingEntity mob:server.getEntitiesOfClass(LivingEntity.class,broadPhase,
                    e -> AbyssStarfallSpell.enemy(owner,e))) {
                if(!StarfallTiming.inside(mob.getX()-getX(),mob.getZ()-getZ(),cos,sin)) continue;
                DamageSources.applyDamage(mob,damage,VoidContent.STARFALL_SPELL.get().getDamageSource(this,owner));
            }
        }
        if (tickCount>=StarfallTiming.DURATION) discard();
    }
    @Override public boolean shouldBeSaved(){return false;}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(20,96,20);}
}
