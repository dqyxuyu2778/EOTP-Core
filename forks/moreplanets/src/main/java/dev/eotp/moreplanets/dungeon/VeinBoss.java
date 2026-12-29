package dev.eotp.moreplanets.dungeon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.entity.PartEntity;

/** Both original Nibiru bosses: regenerative stationary vine pull, and the large boss's three phases. */
public final class VeinBoss extends Monster {
 private static final EntityDataAccessor<Boolean> PULL=SynchedEntityData.defineId(VeinBoss.class,EntityDataSerializers.BOOLEAN);
 private final BossRuntime runtime=new BossRuntime(this);
 private final HitPart[] parts;
 private boolean storm;
 public VeinBoss(EntityType<? extends Monster> type,Level level) {
  super(type,level);setPersistenceRequired();xpReward=0;
  parts=type==BossContent.VEIN.get()?new HitPart[]{new HitPart(this,7,5,0,13,0),new HitPart(this,6,2,0,13,-6),new HitPart(this,6,2,6,13,0),new HitPart(this,6,2,-6,13,0),new HitPart(this,6,2,0,13,6),new HitPart(this,7,5,0,10,0),new HitPart(this,7,5,0,5,0),new HitPart(this,7,5,0,0,0)}:new HitPart[0];
  setId(parts.length==0?getId():ENTITY_COUNTER.getAndAdd(parts.length+1)+1);
 }
 public boolean mini() { return getType()==BossContent.MINI_VEIN.get(); }
 public boolean pulling() { return entityData.get(PULL); }
 @Override protected void defineSynchedData(SynchedEntityData.Builder data) { super.defineSynchedData(data);data.define(PULL,false); }
 @Override public void setId(int id) { super.setId(id);if(parts!=null)for(int i=0;i<parts.length;i++)parts[i].setId(id+i+1); }
 @Override public boolean isMultipartEntity() { return parts!=null&&parts.length>0; }
 @Override public PartEntity<?>[] getParts() { return parts; }
 @Override public void aiStep() {
  super.aiStep();setDeltaMovement(getDeltaMovement().multiply(0,.5,0));
  for(HitPart part:parts) { part.xo=part.getX();part.yo=part.getY();part.zo=part.getZ();part.setPos(position().add(part.offset)); }
  if(level().isClientSide||!isAlive())return;
  runtime.update();boolean small=mini();
  if(tickCount%(small?60:40)==0)heal(small?5:10);
  if(small)entityData.set(PULL,tickCount%300>150);
  else if(getHealth()<=getMaxHealth()/3) {
   if(level() instanceof ServerLevel server&&level().dimension().location().toString().equals("moreplanets:nibiru")) { server.setWeatherParameters(0,(300+random.nextInt(600))*20,true,true);storm=true; }
   if(random.nextFloat()>.975F) { Player target=level().getNearestPlayer(this,32);if(target!=null&&!target.isCreative()) { var bolt=dev.eotp.moreplanets.PlanetLightningContent.NIBIRU.get().create(level());if(bolt!=null) { bolt.moveTo(target.position());level().addFreshEntity(bolt); } } }
  }else if(getHealth()<=getMaxHealth()/2)entityData.set(PULL,tickCount%600>300);
  else {
   entityData.set(PULL,false);
   if(tickCount%200==0&&level().getEntitiesOfClass(BossMinions.Floater.class,getBoundingBox().inflate(32),m->!m.cheese()).size()<=32)for(int x:new int[]{-2,2})for(int z:new int[]{-2,2}) {
    var minion=BossContent.VEIN_MINION.get().create(level());if(minion!=null) { minion.moveTo(getX()+x,getY()+12,getZ()+z,0,0);minion.setAbsorptionAmount(20);level().addFreshEntity(minion); }
   }
  }
  if(pulling()) {
   int range=small?32:16;double lift=small?4:12;
   for(Player player:level().getEntitiesOfClass(Player.class,new AABB(getX()-range,getY()-range,getZ()-range,getX()+range,getY()+range,getZ()+range),p->!p.isCreative()&&!p.isSpectator())) {
    player.setDeltaMovement(position().add(0,lift,0).subtract(player.position()).scale(.025));player.hurtMarked=true;
   }
   for(Player player:level().getEntitiesOfClass(Player.class,new AABB(getX()-1,getY()-1,getZ()-1,getX()+5,getY()+(small?6.5:12.5),getZ()+5),p->!p.isCreative()))player.hurt(damageSources().mobAttack(this),small?4:8);
  }
 }
 @Override protected void tickDeath() { deathTime++;entityData.set(PULL,false);if(storm&&level() instanceof ServerLevel server) { server.setWeatherParameters(0,(300+random.nextInt(600))*20,true,false);storm=false; }runtime.death(deathTime,200,mini()?"nibiru_dungeon_key_bow":"nibiru_dungeon_key_blade",()->{}); }
 @Override public boolean hurt(DamageSource source,float damage) { if(!mini()&&(source.is(DamageTypes.LIGHTNING_BOLT)||source.getDirectEntity() instanceof BossProjectile p&&p.getType()==BossContent.VEIN_BALL.get()))return false;return super.hurt(source,damage); }
 @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }
 @Override public boolean isPushable() { return false; }
 @Override public void knockback(double strength,double x,double z) {}
 @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource source) { return false; }
 @Override public boolean removeWhenFarAway(double distance) { return false; }
 @Override public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player);runtime.bar.addPlayer(player); }
 @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player);runtime.bar.removePlayer(player); }
 @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag);tag.putBoolean("VinePull",pulling());tag.putBoolean("Storm",storm); }
 @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag);entityData.set(PULL,tag.getBoolean("VinePull"));storm=tag.getBoolean("Storm"); }
 private static final class HitPart extends PartEntity<VeinBoss> {
  private final EntityDimensions dimensions;private final Vec3 offset;
  HitPart(VeinBoss owner,float width,float height,double x,double y,double z) { super(owner);dimensions=EntityDimensions.scalable(width,height);offset=new Vec3(x,y,z);refreshDimensions(); }
  @Override public EntityDimensions getDimensions(Pose pose) { return dimensions==null?EntityDimensions.scalable(1,1):dimensions; }
  @Override protected void defineSynchedData(SynchedEntityData.Builder data) {}
  @Override protected void readAdditionalSaveData(CompoundTag tag) {}
  @Override protected void addAdditionalSaveData(CompoundTag tag) {}
  @Override public boolean isPickable() { return true; }
  @Override public boolean hurt(DamageSource source,float damage) { return getParent().hurt(source,damage); }
  @Override public boolean is(Entity entity) { return this==entity||getParent()==entity; }
  @Override public boolean shouldBeSaved() { return false; }
 }
}
