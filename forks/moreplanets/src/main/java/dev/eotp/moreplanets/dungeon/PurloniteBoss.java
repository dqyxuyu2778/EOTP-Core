package dev.eotp.moreplanets.dungeon;

import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.*;
import dev.eotp.moreplanets.ExpansionContent;

/** Original Diona slime boss: four shield tentacles, 500 health, rapid jumps and death minions. */
public final class PurloniteBoss extends Slime {
  @Override protected net.minecraft.sounds.SoundEvent getJumpSound() {
   return isTiny() ? dev.eotp.moreplanets.PlanetSounds.SMALL_JUMP.get() : super.getJumpSound();
  }
 private static final EntityDataAccessor<Boolean> BARRIER=SynchedEntityData.defineId(PurloniteBoss.class,EntityDataSerializers.BOOLEAN);
 private final BossRuntime runtime=new BossRuntime(this);private boolean tentaclesSpawned;
 public PurloniteBoss(EntityType<? extends Slime> type,Level level) { super(type,level);xpReward=0;setPersistenceRequired(); }
 @Override protected void defineSynchedData(SynchedEntityData.Builder data) { super.defineSynchedData(data);data.define(BARRIER,false); }
 public boolean barrier() { return entityData.get(BARRIER); }
 @Override public void setSize(int size,boolean reset) { super.setSize(5,reset);getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(12);getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.7);if(reset)setHealth(500); }
 @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level,DifficultyInstance difficulty,MobSpawnType reason,SpawnGroupData group) {
  setSize(5,true);
  if(!tentaclesSpawned) { for(int x:new int[]{-5,5})for(int z:new int[]{-5,5}) { var tentacle=BossContent.TENTACLE.get().create(level.getLevel());if(tentacle!=null) { tentacle.moveTo(getX()+x,getY()+2.5,getZ()+z,0,0);level.addFreshEntity(tentacle); } }tentaclesSpawned=true; }
  return group;
 }
 @Override public void tick() { super.tick();if(!level().isClientSide) { entityData.set(BARRIER,!level().getEntitiesOfClass(PurloniteTentacle.class,getBoundingBox().inflate(32),Entity::isAlive).isEmpty());runtime.update(); } }
 @Override protected void tickDeath() { deathTime++;runtime.death(deathTime,120,"diona_dungeon_key",()->{
  int count=8+random.nextInt(8);for(int k=0;k<count;k++) { var minion=BossContent.SLIME_MINION.get().create(level());if(minion!=null) { minion.setSize(2,true);minion.moveTo(getX()+(k%2-.5F)*5/4,getY()+.5,getZ()+(k/2F-.5F)*5/4,random.nextFloat()*360,0);minion.setPersistenceRequired();level().addFreshEntity(minion); } }
 }); }
 @Override public boolean hurt(DamageSource source,float damage) { if(barrier()&&!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)&&!(source.getEntity() instanceof net.minecraft.world.entity.player.Player p&&p.isCreative()))return false;return super.hurt(source,damage); }
 @Override protected void dealDamage(LivingEntity target) { if(hasLineOfSight(target)&&distanceToSqr(target)<512&&target.hurt(damageSources().mobAttack(this),12))target.addEffect(new MobEffectInstance(ExpansionContent.PURLONITE,200,1),this); }
 @Override protected int getJumpDelay() { return random.nextInt(2)+3; }
 @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }
 @Override public boolean isPushable() { return false; }
 @Override public void knockback(double strength,double x,double z) {}
 @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource source) { return false; }
 @Override public boolean removeWhenFarAway(double distance) { return false; }
 @Override public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player);runtime.bar.addPlayer(player); }
 @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player);runtime.bar.removePlayer(player); }
 @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag);tag.putBoolean("TentaclesSpawned",tentaclesSpawned);tag.putBoolean("Barrier",barrier()); }
 @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag);tentaclesSpawned=tag.getBoolean("TentaclesSpawned");entityData.set(BARRIER,tag.getBoolean("Barrier")); }
}
