package dev.eotp.core.integration.voidschool;

import io.redspace.ironsspellbooks.entity.spells.AbstractMagicProjectile;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import java.util.Optional;

/** Virtual weapon model only: never creates a dropped or collectable AoA item. */
public final class VoidArsenalBlade extends AbstractMagicProjectile {
    private static final EntityDataAccessor<ItemStack> WEAPON=SynchedEntityData.defineId(VoidArsenalBlade.class,EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> COLOR=SynchedEntityData.defineId(VoidArsenalBlade.class,EntityDataSerializers.INT);
    private int theme;
    private Vec3 destination;
    private FrontalSalvo salvo;
    void group(FrontalSalvo s){salvo=s;}
    @Override protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && (salvo==null || salvo.inside(e.getBoundingBox().getCenter()));
    }
    void setDestination(Vec3 point) { destination=point; }
    public void setTheme(int theme) { this.theme = theme; }
    private boolean impacted;
    private Vec3[] trail;
    private int trailHead, trailSize;

    public int trailSize() { return trailSize; }
    public Vec3 trailPoint(int ticksAgo) { return trail[Math.floorMod(trailHead - ticksAgo, trail.length)]; }
    public VoidArsenalBlade(EntityType<? extends VoidArsenalBlade> type,Level level){super(type,level);}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(WEAPON,ItemStack.EMPTY);b.define(COLOR,0);}
    public void setWeapon(ItemStack stack){entityData.set(WEAPON,stack.copyWithCount(1));}
    public ItemStack weapon(){return entityData.get(WEAPON);}
    public void setColorIndex(int i){entityData.set(COLOR,Math.floorMod(i,7));}
    public int colorIndex(){return entityData.get(COLOR);}
    @Override public float getSpeed(){
        return destination==null?1.8f:(float)FrontBarrage.speed(destination.distanceTo(position()));
    }
    @Override protected double getDefaultGravity(){return 0.;}
    @Override public Optional<Holder<SoundEvent>> getImpactSound(){return Optional.empty();}
    @Override public void tick() {
        if (level().isClientSide()) {
            if (trail == null) trail = new Vec3[5];
            trailHead = (trailHead + 1) % trail.length;
            trail[trailHead] = position();
            trailSize = Math.min(trailSize + 1, trail.length);
        }
        super.tick();
        if (!level().isClientSide() && !isRemoved() && !impacted) {
            boolean passed = destination!=null && destination.subtract(position()).dot(getDeltaMovement())<=0;
            if(passed || tickCount>=80) miss(passed?destination:position(),new Vec3(0,1,0));
        }
    }
    @Override protected void onHitEntity(EntityHitResult hit) {
        if (!(level() instanceof net.minecraft.server.level.ServerLevel server) || impacted) return;
        if (hit.getEntity() instanceof LivingEntity victim && getOwner() instanceof LivingEntity owner
                && TrinityImpact.canHit(owner,victim)) {
            impacted=true;
            TrinityImpact.spawn(server,TrinityImpact.HIT,theme,victim.position().add(0,.023,0),
                    victim,owner,ItemStack.EMPTY,getDamage(),new Vec3(0,1,0),salvo);
            discard();
        } else if (hit.getEntity()!=getOwner()) miss(hit.getLocation(),getDeltaMovement().reverse().normalize());
    }
    @Override protected void onHitBlock(BlockHitResult hit) {
        miss(hit.getLocation(),Vec3.atLowerCornerOf(hit.getDirection().getNormal()));
    }
    private void miss(Vec3 at,Vec3 normal) {
        if (!(level() instanceof net.minecraft.server.level.ServerLevel server) || impacted) return;
        impacted=true;
        if(getOwner() instanceof LivingEntity owner)
            TrinityImpact.spawn(server,TrinityImpact.MISS,theme,at,null,owner,ItemStack.EMPTY,getDamage(),normal,salvo);
        discard();
    }
    @Override public void trailParticles() {}
    @Override public void impactParticles(double x,double y,double z){}
    @Override public boolean shouldBeSaved(){return false;}
    @Override protected void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);tag.putInt("VoidColor",colorIndex());}
    @Override protected void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);setColorIndex(tag.getInt("VoidColor"));}
}
