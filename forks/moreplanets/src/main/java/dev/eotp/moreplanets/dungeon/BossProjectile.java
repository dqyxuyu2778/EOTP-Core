package dev.eotp.moreplanets.dungeon;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import dev.eotp.moreplanets.ExpansionContent;
/** Native accelerating projectile with the original More Planets hit effects. */
public final class BossProjectile extends AbstractHurtingProjectile {
 public BossProjectile(EntityType<? extends AbstractHurtingProjectile> type,Level level) { super(type,level); }
 public static void shoot(Mob owner,LivingEntity target,int kind,Vec3 origin,Vec3 direction) {
  var type=kind==0?BossContent.CHEESE_SPORE:kind==1?BossContent.SMALL_CHEESE_SPORE:BossContent.VEIN_BALL;
  BossProjectile shot=type.get().create(owner.level());if(shot==null)return;shot.setOwner(owner);shot.setPos(origin);shot.setDeltaMovement(direction.normalize().scale(.1));owner.level().addFreshEntity(shot);
 }
 @Override protected boolean shouldBurn() { return false; }
 @Override protected void onHit(HitResult hit) {
  super.onHit(hit);if(level().isClientSide)return;
  boolean large=getType()==BossContent.CHEESE_SPORE.get(),cheese=getType()!=BossContent.VEIN_BALL.get();
  if(hit instanceof EntityHitResult entity){var damage=damageSources().thrown(this,getOwner());if(entity.getEntity().hurt(damage,large||!cheese?5:2.5F)&&level() instanceof net.minecraft.server.level.ServerLevel server)net.minecraft.world.item.enchantment.EnchantmentHelper.doPostAttackEffects(server,entity.getEntity(),damage);}
  if(cheese&&random.nextInt(large?4:5)==0) {
   int count=random.nextInt(16)==0?(large?4:2):1;
   for(int i=0;i<count;i++) { var slime=ExpansionContent.SLIME.get().create(level());if(slime!=null) { slime.moveTo(getX(),getY(),getZ(),getYRot(),0);slime.setSize(1,true);slime.setAbsorptionAmount(large?10:2);level().addFreshEntity(slime); } }
  }
  if(large)level().explode(this,getX(),getY(),getZ(),1,false,Level.ExplosionInteraction.MOB);discard();
 }
 @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source,float amount) { if(getType()==BossContent.SMALL_CHEESE_SPORE.get()||isInvulnerableTo(source)||source.getEntity()==null)return false;setDeltaMovement(source.getEntity().getLookAngle());accelerationPower=.1;hasImpulse=true;if(source.getEntity() instanceof LivingEntity living)setOwner(living);return true; }
 @Override public void tick() { super.tick();if(tickCount>1200)discard(); }
}
