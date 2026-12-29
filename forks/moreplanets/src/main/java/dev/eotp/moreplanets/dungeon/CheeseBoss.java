package dev.eotp.moreplanets.dungeon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

/** Original arrow-only flying boss, 60-tick spore cycle and ten half-health minion waves. */
public final class CheeseBoss extends FlyingMob {
 private final BossRuntime runtime=new BossRuntime(this);private int attackTimer,spawnCount=10,moveCooldown;private Vec3 destination;
 public CheeseBoss(EntityType<? extends FlyingMob> type,Level level) { super(type,level);setPersistenceRequired();xpReward=0; }
 @Override public void aiStep() {
  super.aiStep();if(level().isClientSide||!isAlive())return;runtime.update();
  Player target=level().getNearestPlayer(this,100);if(target!=null&&(target.isCreative()||target.isSpectator()))target=null;
  if(destination==null||position().distanceToSqr(destination)<1||position().distanceToSqr(destination)>3600)destination=position().add((random.nextFloat()*2-1)*16,(random.nextFloat()*2-1)*16,(random.nextFloat()*2-1)*16);
  if(--moveCooldown<=0) { moveCooldown=random.nextInt(5)+2;Vec3 d=destination.subtract(position()),step=d.normalize();AABB box=getBoundingBox();boolean clear=true;for(int i=1;i<d.length();i++) { box=box.move(step);if(!level().noCollision(this,box)) { clear=false;break; } }if(clear)setDeltaMovement(getDeltaMovement().add(step.scale(.1)));else destination=null; }
  if(target!=null) {
   getLookControl().setLookAt(target,360,360);setYRot((float)(-Math.atan2(target.getX()-getX(),target.getZ()-getZ())*180/Math.PI));yBodyRot=getYRot();
   if(distanceToSqr(target)<4096&&hasLineOfSight(target)) { if(++attackTimer==20) { Vec3 origin=position().add(getLookAngle().scale(2)).add(0,getBbHeight()-.5,0);BossProjectile.shoot(this,target,0,origin,target.position().add(0,target.getBbHeight(),0).subtract(origin));playSound(net.minecraft.sounds.SoundEvents.SLIME_JUMP,1,.3F);attackTimer=-40; } }else if(attackTimer>0)--attackTimer;
  }
  if(spawnCount>0&&getHealth()<=getMaxHealth()/2&&getPersistentData().contains("DungeonSpawner")&&tickCount%100==0) {
   for(int x:new int[]{-2,2})for(int z:new int[]{-2,2}) { var floater=BossContent.CHEESE_FLOATER.get().create(level());if(floater!=null) { floater.moveTo(getX()+x,getY(),getZ()+z,0,0);floater.setAbsorptionAmount(25);floater.getPersistentData().putBoolean("Minion",true);if(level().noCollision(floater))level().addFreshEntity(floater); } }spawnCount--;
  }
 }
 @Override public boolean hurt(DamageSource source,float damage) { return (source.is(net.minecraft.world.damagesource.DamageTypes.ARROW)||source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))&&super.hurt(source,damage); }
 @Override protected void tickDeath() { deathTime++;runtime.death(deathTime,150,"chalos_dungeon_key",()->{}); }
 @Override public boolean isPushable() { return false; }
 @Override public void knockback(double strength,double x,double z) {}
 @Override public boolean removeWhenFarAway(double distance) { return false; }
 @Override public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player);runtime.bar.addPlayer(player); }
 @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player);runtime.bar.removePlayer(player); }
 @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag);tag.putInt("SpawnCount",spawnCount); }
 @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag);if(tag.contains("SpawnCount"))spawnCount=tag.getInt("SpawnCount"); }
}
