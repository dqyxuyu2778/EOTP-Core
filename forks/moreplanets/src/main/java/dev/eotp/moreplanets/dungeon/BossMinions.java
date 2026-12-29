package dev.eotp.moreplanets.dungeon;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import dev.eotp.moreplanets.ExpansionContent;

public final class BossMinions {
 public static class Worm extends Monster {
  @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
   return getType()==BossContent.WORM.get() ? dev.eotp.moreplanets.PlanetSounds.WORM_HURT.get() : super.getHurtSound(source);
  }
  @Override protected net.minecraft.sounds.SoundEvent getDeathSound() {
   return getType()==BossContent.WORM.get() ? dev.eotp.moreplanets.PlanetSounds.WORM_HURT.get() : super.getDeathSound();
  }
  public Worm(EntityType<? extends Monster> type,Level level) { super(type,level); }
  @Override protected void registerGoals() { goalSelector.addGoal(1,new FloatGoal(this));goalSelector.addGoal(2,new MeleeAttackGoal(this,1,false));goalSelector.addGoal(4,new WaterAvoidingRandomStrollGoal(this,1));targetSelector.addGoal(1,new HurtByTargetGoal(this));targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true)); }
  @Override public boolean doHurtTarget(Entity target) { boolean hit=super.doHurtTarget(target);if(hit&&getType()==NibiruMobs.GIANT_WORM.get())NibiruMobs.infect(target);if(hit&&getType()==BossContent.WORM.get()&&target instanceof LivingEntity living)living.addEffect(new MobEffectInstance(ExpansionContent.PURLONITE,40));return hit; }
  @Override public boolean canBeAffected(MobEffectInstance effect) { return !effect.is(ExpansionContent.PURLONITE)&&super.canBeAffected(effect); }
  @Override public void die(DamageSource source) {
   if(!level().isClientSide&&getType()==BossContent.WORM.get()&&random.nextInt(5)==0) {
    for(Player p:level().getEntitiesOfClass(Player.class,getBoundingBox().inflate(2.5,1.5,2.5)))p.addEffect(new MobEffectInstance(ExpansionContent.PURLONITE,24));
    level().playSound(null,blockPosition(),dev.eotp.moreplanets.PlanetSounds.WORM_EXPLODE.get(),net.minecraft.sounds.SoundSource.HOSTILE,1,1);
    level().explode(this,getX(),getY(),getZ(),.5F+random.nextInt(2),Level.ExplosionInteraction.MOB);
    var worm=BossContent.ALBETIUS_WORM.get().create(level());if(worm!=null) { worm.moveTo(position(),random.nextFloat()*360,0);level().addFreshEntity(worm); }
   }super.die(source);
  }
 }
 public static final class SlimeMinion extends Slime {
  @Override protected net.minecraft.sounds.SoundEvent getJumpSound() {
   return isTiny() ? dev.eotp.moreplanets.PlanetSounds.SMALL_JUMP.get() : super.getJumpSound();
  }
  public SlimeMinion(EntityType<? extends Slime> type,Level level) { super(type,level); }
  @Override protected void dealDamage(LivingEntity target) { if(hasLineOfSight(target)&&distanceToSqr(target)<1&&target.hurt(damageSources().mobAttack(this),getSize()))target.addEffect(new MobEffectInstance(ExpansionContent.PURLONITE,200,1),this); }
  @Override protected int getJumpDelay() { return random.nextInt(2)+3; }
  @Override public boolean canBeAffected(MobEffectInstance effect) { return !effect.is(ExpansionContent.PURLONITE)&&super.canBeAffected(effect); }
  @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource source) { return false; }
 }
 public static final class Floater extends Monster {
  private int attackTime,attackStep,heightTimer;private float heightOffset;
  public Floater(EntityType<? extends Monster> type,Level level) { super(type,level); }
  public boolean cheese() { return getType()==BossContent.CHEESE_FLOATER.get(); }
  @Override protected void registerGoals() {
   goalSelector.addGoal(5,new MoveTowardsRestrictionGoal(this,1));goalSelector.addGoal(7,new WaterAvoidingRandomStrollGoal(this,1));goalSelector.addGoal(8,new LookAtPlayerGoal(this,Player.class,8));goalSelector.addGoal(8,new RandomLookAroundGoal(this));
   targetSelector.addGoal(1,new HurtByTargetGoal(this));targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
  }
  @Override public void aiStep() {
   if(!onGround()&&getDeltaMovement().y<0)setDeltaMovement(getDeltaMovement().multiply(1,.35,1));
   if(!level().isClientSide&&isAlive()) {
    if(--heightTimer<=0) { heightTimer=75;heightOffset=.5F+(float)random.nextGaussian()*2.5F; }
    LivingEntity target=getTarget();--attackTime;
    if(target!=null&&target.isAlive()) {
     if(target.getEyeY()>getEyeY()+heightOffset)setDeltaMovement(getDeltaMovement().add(0,(.3-getDeltaMovement().y)*.3,0));
     double dist=distanceToSqr(target);
     if(dist<1.5) { if(attackTime<=0) { attackTime=20;doHurtTarget(target); }getMoveControl().setWantedPosition(target.getX(),target.getY(),target.getZ(),1); }
     else if(dist<30&&hasLineOfSight(target)) {
      if(attackTime<=0) { ++attackStep;attackTime=attackStep==1?35:attackStep<=6?5:50;if(attackStep>6)attackStep=0;
       if(attackStep>1) { double spread=Math.sqrt(Math.sqrt(dist))*.5;Vec3 origin=position().add(0,getBbHeight()/2+.5,0);Vec3 direction=target.position().add(0,target.getBbHeight()/2,0).subtract(origin).add(random.nextGaussian()*spread,0,random.nextGaussian()*spread);BossProjectile.shoot(this,target,cheese()?1:2,origin,direction); }
      }getLookControl().setLookAt(target,10,10);
     }else { getNavigation().stop();getMoveControl().setWantedPosition(target.getX(),target.getY(),target.getZ(),1); }
    }
   }super.aiStep();
  }
  @Override public boolean hurt(DamageSource source,float damage) { if(source.getDirectEntity() instanceof BossProjectile shot&&shot.getType()==(cheese()?BossContent.SMALL_CHEESE_SPORE.get():BossContent.VEIN_BALL.get()))return false;return super.hurt(source,damage); }
  @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource source) { return false; }
  @Override public boolean canBeAffected(MobEffectInstance effect) { return !effect.is(ExpansionContent.SPORE)&&super.canBeAffected(effect); }
 }
}
