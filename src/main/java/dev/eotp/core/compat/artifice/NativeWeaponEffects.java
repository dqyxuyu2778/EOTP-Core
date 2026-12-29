package dev.eotp.core.compat.artifice;
import dev.eotp.core.compat.artifice.mixin.*;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.entity.spells.LightningStrike;
import io.redspace.ironsspellbooks.effect.EchoingStrikesEffect;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.tslat.aoa3.content.item.weapon.gun.AoAGun;
import net.tslat.tme.api.object.RayTrace;
import com.rekindled.embers.api.projectile.*;
import java.util.*;
public final class NativeWeaponEffects {
 public static void damage(LivingDamageEvent.Post event){
  if(event.getNewDamage()<=0||!(event.getEntity().level() instanceof ServerLevel level)||!(event.getSource().getDirectEntity() instanceof Bullet bullet)||!(bullet.getOwner() instanceof LivingEntity owner))return;
  var profile=bullet.getProfile();if(profile==null)return;var target=event.getEntity();
  String mark="eotp_accessories_"+target.getUUID();if(bullet.getPersistentData().getBoolean(mark))return;bullet.getPersistentData().putBoolean(mark,true);
  if(WeaponAccessories.has(profile,AccessoryKind.GOLDEN_FURY))aoaHit("golden_fury",level,owner,target,bullet,event.getNewDamage());
  if(WeaponAccessories.has(profile,AccessoryKind.ELECTINATOR))aoaHit("electinator",level,owner,target,bullet,event.getNewDamage());
  if(WeaponAccessories.has(profile,AccessoryKind.COLOUR_CANNON)){
   var bad=BuiltInRegistries.MOB_EFFECT.holders().filter(h->h.key().location().getNamespace().equals("minecraft")&&h.value().getCategory()==MobEffectCategory.HARMFUL&&!h.value().isInstantenous()).toList();
   if(!bad.isEmpty())target.addEffect(new MobEffectInstance(bad.get(level.random.nextInt(bad.size())),100),owner);
  }
  if(WeaponAccessories.has(profile,AccessoryKind.TERRA_BLADE))terra(level,owner,target,event.getNewDamage());
  if(WeaponAccessories.has(profile,AccessoryKind.LIGHTNING_STRIKE)){
   var strike=new LightningStrike(level);strike.setOwner(owner);strike.setPos(target.position());
   strike.setDamage(SpellRegistry.THUNDERSTORM_SPELL.get().getSpellPower(1,owner));level.addFreshEntity(strike);
  }
  if(WeaponAccessories.has(profile,AccessoryKind.ECHO_ROUND_II)){
   int amp=((EchoSpellInvoker)SpellRegistry.ECHOING_STRIKES_SPELL.get()).eotp$amplifier(1,owner);
   EchoEffectInvoker.eotp$sword(owner,level,target,event.getNewDamage()*EchoingStrikesEffect.getDamageModifier(amp,owner));
  }
  if(WeaponAccessories.has(profile,AccessoryKind.MALEDICTUS))halberds(level,owner,target.position());
  if(WeaponAccessories.has(profile,AccessoryKind.IGNIS)){
   var p=target.position();level.addFreshEntity(new com.github.L_Ender.cataclysm.entity.effect.Flame_Strike_Entity(level,p.x,p.y,p.z,owner.getYRot(),30,68,0,5,8,6,true,owner));
  }
  for(var effect:profile.peek(PotionBullet.EFFECTS))target.addEffect(new MobEffectInstance(effect.getEffect(),PotionBullet.HIT_TICKS,effect.getAmplifier()),owner);
 }
 private static void aoaHit(String id,ServerLevel level,LivingEntity owner,LivingEntity target,Bullet bullet,float damage){
  ItemStack stack=BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("aoa3",id)).getDefaultInstance();
  if(!(stack.getItem() instanceof AoAGun gun))return;
  var context=gun.createFiringContext(stack,owner,InteractionHand.MAIN_HAND).damage(damage).build();
  var projectile=gun.createProjectileEntity(level,context);projectile.asEntity().setPos(bullet.position());
  ((AoAGunEffectsInvoker)gun).eotp$nativeHit(level,projectile,RayTrace.wrap(bullet.position(),new EntityHitResult(target,target.getBoundingBox().getCenter())),target,damage);
 }
 private static void terra(ServerLevel level,LivingEntity owner,LivingEntity target,float damage){
  var type=BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("pasterdream","terrasword_wave"));
  if(!(type.create(level) instanceof com.pasterdream.pasterdreammod.entity.mob.TerraswordWaveEntity wave))return;
  var direction=target.getBoundingBox().getCenter().subtract(owner.getEyePosition()).normalize();
  wave.setPos(target.getBoundingBox().getCenter().subtract(direction.scale(3)));
  wave.finalizeSpawn(level,level.getCurrentDifficultyAt(wave.blockPosition()),MobSpawnType.MOB_SUMMONED,null);
  wave.getPersistentData().putDouble("paster_atk",damage);wave.getPersistentData().putUUID("eotp_homing_target",target.getUUID());
  wave.getPersistentData().putUUID("eotp_wave_owner",owner.getUUID());wave.setNoAi(true);wave.setDeltaMovement(direction.scale(0.7));
  wave.setAnimation("1");level.addFreshEntity(wave);
 }
 public static void tick(EntityTickEvent.Pre event){
  var e=event.getEntity();if(!(e.level() instanceof ServerLevel level)||!e.getPersistentData().hasUUID("eotp_homing_target"))return;
  var target=level.getEntity(e.getPersistentData().getUUID("eotp_homing_target"));if(target==null||!target.isAlive()){e.discard();return;}
  var v=target.getBoundingBox().getCenter().subtract(e.position()).normalize().scale(0.7);e.setDeltaMovement(v);
  float yaw=(float)(Math.atan2(v.z,v.x)*180/Math.PI)-90;e.setYRot(yaw);e.setYHeadRot(yaw);e.setYBodyRot(yaw);
 }
 private static void halberds(ServerLevel level,LivingEntity owner,Vec3 center){
  var nativeItem=(SoulRenderInvoker)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cataclysm","soul_render"));
  // Original Soul Render shift skill: 7 branches, 5 blades, radius 1 + i, curve .2, delay i+1.
  float increment=(float)(Math.PI*2/7);
  for(int branch=0;branch<7;branch++)for(int i=0;i<5;i++){
   double radius=1+i;float angle=(float)(increment*branch+i*increment+i*.2);
   nativeItem.eotp$halberd(center.x+radius*Math.cos(angle),center.z+radius*Math.sin(angle),center.y-5,center.y+3,angle,i+1,level,owner);
  }
 }
 public static boolean fireEmber(ServerLevel level,Bullet bullet){
  double range=com.rekindled.embers.ConfigManager.BLAZING_RAY_MAX_DISTANCE.get();
  var ray=new ProjectileRay(bullet.getOwner(),bullet.position(),bullet.position().add(bullet.getDeltaMovement().normalize().scale(range)),bullet.getProfile().value(io.redspace.irons_artifice.data.ShotComponents.PIERCING)>0,new IProjectileEffect(){
   @Override public void onHit(net.minecraft.world.level.Level world,HitResult hit,IProjectilePreset projectile){if(hit.getType()!=HitResult.Type.MISS)((BulletHitInvoker)bullet).eotp$hit(hit);}
  });
  if(WeaponAccessories.has(bullet.getProfile(),AccessoryKind.COLOUR_CANNON)){
   var particle=bullet.getProfile().peek(io.redspace.irons_artifice.data.ShotComponents.PARTICLE_TRAIL).getParticles().getFirst();
   if(particle instanceof io.redspace.irons_artifice.client.particle.ColorTransitionParticleOption color)ray.setColor(color.getFromColor());
  }
  ray.shoot(level);return true;
 }
}
