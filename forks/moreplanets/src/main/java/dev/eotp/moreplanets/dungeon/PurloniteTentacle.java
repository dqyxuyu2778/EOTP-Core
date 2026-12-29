package dev.eotp.moreplanets.dungeon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import dev.eotp.moreplanets.ExpansionContent;

/** Original regenerating damage accumulator (2048 threshold), not ordinary mob health. */
public final class PurloniteTentacle extends Entity {
 private static final EntityDataAccessor<Float> DAMAGE=SynchedEntityData.defineId(PurloniteTentacle.class,EntityDataSerializers.FLOAT);
 public PurloniteTentacle(EntityType<?> type,Level level) { super(type,level); }
 @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(DAMAGE,0F); }
 @Override public boolean isPickable() { return isAlive(); }
 @Override public boolean canBeCollidedWith() { return isAlive(); }
 @Override public void tick() {
  super.tick();setDeltaMovement(getDeltaMovement().add(0,-.04,0));move(MoverType.SELF,getDeltaMovement());if(onGround())setDeltaMovement(Vec3.ZERO);
  if(!level().isClientSide) {
   entityData.set(DAMAGE,Math.max(0,entityData.get(DAMAGE)-1));
   if(level().getEntitiesOfClass(PurloniteBoss.class,getBoundingBox().inflate(32),Entity::isAlive).isEmpty()) { discard();return; }
   if(tickCount%100==0&&level().getEntitiesOfClass(BossMinions.Worm.class,getBoundingBox().inflate(5)).size()<=16)for(int i=0,n=1+random.nextInt(2);i<n;i++) {
    var worm=BossContent.WORM.get().create(level());if(worm!=null) { worm.moveTo(getX()+random.nextDouble()-random.nextDouble(),getY()+random.nextInt(3),getZ()+random.nextDouble()-random.nextDouble(),0,0);if(level().noCollision(worm))level().addFreshEntity(worm); }
   }
  }
 }
 @Override public boolean hurt(DamageSource source,float amount) {
  if(isInvulnerableTo(source))return false;if(level().isClientSide||!isAlive())return true;
  entityData.set(DAMAGE,entityData.get(DAMAGE)+amount*10);playSound(ExpansionContent.INFECTED_ATTACK.get());
  if(entityData.get(DAMAGE)>2048||source.getEntity() instanceof Player p&&p.isCreative()) {
   for(var entity:level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(4)))entity.addEffect(new MobEffectInstance(ExpansionContent.PURLONITE,120));
   level().explode(this,getX(),getY(),getZ(),1+random.nextFloat(),Level.ExplosionInteraction.MOB);
   spawnAtLocation(new net.minecraft.world.item.ItemStack(ExpansionContent.SHARD.get(),1+random.nextInt(4)));discard();
  }return true;
 }
 @Override protected void addAdditionalSaveData(CompoundTag tag) { tag.putFloat("Damage",entityData.get(DAMAGE)); }
 @Override protected void readAdditionalSaveData(CompoundTag tag) { entityData.set(DAMAGE,tag.getFloat("Damage")); }
}
