package dev.eotp.core.integration.aoaspells;

import dev.eotp.core.integration.AoAStaffSpells.StaffSpell;
import io.redspace.ironsspellbooks.api.entity.NoKnockbackProjectile;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.entity.spells.AbstractMagicProjectile;
import io.redspace.ironsspellbooks.entity.spells.AbstractShieldEntity;
import io.redspace.ironsspellbooks.entity.spells.ShieldPart;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.entity.PartEntity;
import static dev.eotp.core.integration.aoaspells.ScrollStyle.*;

/**
 * Uses the Iron projectile base, not MagicMissileProjectile's hard-coded ender spell impact.
 * Spell id, level, damage snapshot, ring origin and sub-shot belong to the entity.
 */
public final class AoAScrollMissile extends AbstractMagicProjectile implements NoKnockbackProjectile,ScrollFlight {
    private static final EntityDataAccessor<String> SPELL=SynchedEntityData.defineId(AoAScrollMissile.class,EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Byte> GATE=SynchedEntityData.defineId(AoAScrollMissile.class,EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> SPLIT=SynchedEntityData.defineId(AoAScrollMissile.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ANCHORED=SynchedEntityData.defineId(AoAScrollMissile.class,EntityDataSerializers.BOOLEAN);
    private UUID ignore;
    private int rank=1;
    private boolean stopped,shield;
    private StaffSpell bound;

    public AoAScrollMissile(EntityType<? extends AoAScrollMissile> type,Level level){
        super(type,level);
        setNoGravity(true);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(SPELL,"");b.define(GATE,(byte)-1);b.define(SPLIT,false);b.define(ANCHORED,false);
    }
    @Override public ScrollStyle design(){return ScrollStyle.get(entityData.get(SPELL));}
    @Override public int gate(){return entityData.get(GATE);}
    @Override public boolean fragment(){return entityData.get(SPLIT);}
    @Override public boolean root(){return design()==ROSIDIAN && anchored();}
    boolean anchored(){return entityData.get(ANCHORED);}
    int rank(){return rank;}
    @Override public float getSpeed(){return fragment()?ScrollRules.CHILD_SPEED:ScrollRules.SPEED;}
    @Override public Optional<Holder<SoundEvent>> getImpactSound(){
        return fragment()||design()==NOXIOUS||gate()>=0||anchored()?Optional.empty():Optional.of(SoundRegistry.ARCANE_IMPACT);
    }
    @Override public void trailParticles(){
        if(ScrollCue.visualsReady||design()==null||anchored())return;
        int c=design().color;
        var rgb=new org.joml.Vector3f((c>>16&255)/255f,(c>>8&255)/255f,(c&255)/255f);
        level().addParticle(new net.minecraft.core.particles.DustParticleOptions(rgb,.75f),getX(),getY(),getZ(),0,0,0);
    }
    @Override public void impactParticles(double x,double y,double z){}

    void configure(LivingEntity owner,ScrollStyle style,int level,float power,int gate,Vec3 at,
                   Vec3 direction,LivingEntity home,UUID excluded,boolean planted){
        setOwner(owner);setPos(at);setDamage(power);rank=level;ignore=excluded;
        entityData.set(SPELL,style.spell);entityData.set(GATE,(byte)gate);
        entityData.set(SPLIT,excluded!=null);entityData.set(ANCHORED,planted);
        if(planted)setDeltaMovement(Vec3.ZERO);
        else {
            shoot(direction.normalize());
            if(home!=null&&canHitEntity(home))setHomingTarget(home);
        }
    }
    private StaffSpell spell(){
        if(bound==null&&design()!=null&&SpellRegistry.getSpell(design().spell) instanceof StaffSpell s)bound=s;
        return bound;
    }
    @Override protected Vec3 homeTowards(Vec3 target,float strength) {
        Vec3 previous=getDeltaMovement();
        if(previous.lengthSqr()<1e-8||anchored())return previous;
        Vec3 result=super.homeTowards(target,strength);
        if(!Double.isFinite(result.lengthSqr())){
            Vec3 direction=target.subtract(position()).normalize();
            result=direction.lengthSqr()>0?direction.scale(previous.length()):previous;
            setDeltaMovement(result);
        }
        return result;
    }
    @Override protected void handleEntityHoming(){
        if(anchored() || (design()==NOXIOUS && tickCount==1))return;
        if(getHomingTarget() instanceof LivingEntity target && getOwner() instanceof LivingEntity caster
                && !ScrollCombat.eligible(caster,target)){stopEntityHoming();return;}
        super.handleEntityHoming();
    }
    @Override public void handleHitDetection(){
        if(!level().isClientSide()&&!anchored()&&!isRemoved()&&!stopped)super.handleHitDetection();
    }
    @Override public void travel(){
        if(!anchored()&&!isRemoved())super.travel();
    }
    @Override public void tick(){
        ScrollStyle s=design();
        if(!level().isClientSide() && (s==null||!s.shot()||spell()==null||!(getOwner() instanceof LivingEntity caster)
                ||!caster.isAlive()||caster.level()!=level()||caster.isSpectator())){
            discard();return;
        }
        super.tick();
        if(isRemoved()||s==null)return;
        if(!anchored() && (s==SUN||s==DESTRUCTION)){
            Vec3 v=getDeltaMovement().scale(ScrollRules.drag(s));
            if(v.lengthSqr()<ScrollRules.SETTLED_SPEED_SQR)anchor(position());
            else setDeltaMovement(v);
        }
        if(!(level() instanceof ServerLevel world)||!(getOwner() instanceof LivingEntity caster))return;
        if(tickCount>=ScrollRules.life(s,fragment(),anchored())){
            if(s==SUN||s==DESTRUCTION){
                ScrollCombat.burst(world,this,spell(),caster,position(),null);
                ScrollCue.send(world,s,ScrollCue.BURST,caster,null,gate(),position());
            }
            discard();return;
        }
        float f=ScrollRules.pulse(s,tickCount,anchored());
        if(f>0)ScrollCombat.pulse(world,this,spell(),caster,f);
    }
    private void anchor(Vec3 at){
        stopEntityHoming();setDeltaMovement(Vec3.ZERO);setPos(at);entityData.set(ANCHORED,true);
    }
    private static LivingEntity living(Entity target){
        if(target instanceof PartEntity<?> part)target=part.getParent();
        return target instanceof LivingEntity victim?victim:null;
    }
    @Override public boolean canHitEntity(Entity target){
        if(stopped||anchored()||!super.canHitEntity(target))return false;
        if(target instanceof ShieldPart||target instanceof AbstractShieldEntity)return true;
        var entity=living(target);
        return entity!=null&&getOwner() instanceof LivingEntity caster && !entity.getUUID().equals(ignore)
                &&ScrollCombat.eligible(caster,entity);
    }
    @Override protected void onHit(HitResult hit){
        // Iron can report the block behind an entity in the same tick. A solid hit is consumed only once.
        if(isRemoved()||stopped||anchored()||hit.getType()==HitResult.Type.MISS)return;
        super.onHit(hit);
    }
    @Override protected void onHitEntity(EntityHitResult hit){
        if(!(level() instanceof ServerLevel world)||!(getOwner() instanceof LivingEntity owner))return;
        shield=hit.getEntity() instanceof ShieldPart||hit.getEntity() instanceof AbstractShieldEntity;
        super.onHitEntity(hit); // Iron shield interception calls onHitBlock.
        if(isRemoved()||shield||spell()==null)return;
        var victim=living(hit.getEntity());
        if(victim==null||!ScrollCombat.eligible(owner,victim))return;
        if(design()==SUN){anchor(hit.getLocation());return;}
        stopped=true;
        boolean landed=ScrollCombat.impact(world,this,spell(),owner,hit.getLocation(),victim);
        if(landed)ScrollCue.send(world,design(),design().sustained()?ScrollCue.BURST:ScrollCue.ENTITY,
                owner,victim,gate(),hit.getLocation());
        consumeEntityImpact(hit,true);
        if(!isRemoved())stopped=false;
    }
    @Override protected void onHitBlock(BlockHitResult hit){
        if(!(level() instanceof ServerLevel world)||!(getOwner() instanceof LivingEntity owner))return;
        if(shield||spell()==null){discard();return;}
        super.onHitBlock(hit);
        if(isRemoved())return;
        var at=hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(.035));
        if(design()==SUN){anchor(at);return;}
        stopped=true;
        ScrollCombat.impact(world,this,spell(),owner,at,null);
        if(design()==ROSIDIAN && hit.getDirection()==net.minecraft.core.Direction.UP)
            AoAScrollProjectiles.launch(world,owner,ROSIDIAN,rank,getDamage(),gate(),at,Vec3.ZERO,null,null,true);
        ScrollCue.send(world,design(),design().sustained()?ScrollCue.BURST:ScrollCue.FLOOR,owner,null,gate(),at);
        discard();
    }
    @Override public void writeSpawnData(RegistryFriendlyByteBuf out){
        super.writeSpawnData(out);
        out.writeVarInt(Math.max(0,tickCount));
    }
    @Override public void readSpawnData(RegistryFriendlyByteBuf in){
        super.readSpawnData(in);
        tickCount=Math.clamp(in.readVarInt(),0,260);
    }
    @Override protected void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);
        tag.putString("ScrollSpell",entityData.get(SPELL));tag.putByte("ScrollGate",(byte)gate());
        tag.putBoolean("ScrollSplit",fragment());tag.putBoolean("ScrollAnchored",anchored());tag.putInt("ScrollRank",rank);
        if(ignore!=null)tag.putUUID("ScrollImmune",ignore);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);
        entityData.set(SPELL,tag.getString("ScrollSpell"));entityData.set(SPLIT,tag.getBoolean("ScrollSplit"));
        entityData.set(ANCHORED,tag.getBoolean("ScrollAnchored"));rank=Math.clamp(tag.getInt("ScrollRank"),1,255);
        if(tag.contains("ScrollGate"))entityData.set(GATE,tag.getByte("ScrollGate"));
        if(tag.hasUUID("ScrollImmune"))ignore=tag.getUUID("ScrollImmune");
        if(anchored())anchor(position());
    }
}
