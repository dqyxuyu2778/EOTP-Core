package dev.eotp.moreplanets;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
/** Original Alien Miner charge/beam cycle and surface traces, native entity targeting and synchronized data. */
public final class AlienMiner extends Monster {
 private static final EntityDataAccessor<Integer> TARGET=SynchedEntityData.defineId(AlienMiner.class,EntityDataSerializers.INT);
 private static final EntityDataAccessor<Boolean> HOVER=SynchedEntityData.defineId(AlienMiner.class,EntityDataSerializers.BOOLEAN);
 private int charge;
 public AlienMiner(EntityType<? extends Monster> type,Level level){super(type,level);xpReward=10;}
 @Override protected void registerGoals(){goalSelector.addGoal(4,new BeamAttack());goalSelector.addGoal(5,new MoveTowardsRestrictionGoal(this,1));goalSelector.addGoal(7,new WaterAvoidingRandomStrollGoal(this,1));goalSelector.addGoal(8,new LookAtPlayerGoal(this,Player.class,8));goalSelector.addGoal(8,new LookAtPlayerGoal(this,Guardian.class,12,.01F));goalSelector.addGoal(9,new RandomLookAroundGoal(this));goalSelector.addGoal(9,new SplashBlood());targetSelector.addGoal(1,new HurtByTargetGoal(this).setAlertOthers());targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,LivingEntity.class,10,true,false,e->!(e instanceof AlienMiner)&&distanceToSqr(e)>5));}
 @Override protected void defineSynchedData(SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(TARGET,0);builder.define(HOVER,true);}
 @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key){super.onSyncedDataUpdated(key);if(TARGET.equals(key))charge=0;}
 public LivingEntity beamTarget(){Entity entity=level().getEntity(entityData.get(TARGET));return entity instanceof LivingEntity living?living:null;}
 public float charged(float partial){return (charge+partial)/80F;}
 public float hover(float partial){if(!entityData.get(HOVER))return 0;float f=net.minecraft.util.Mth.sin((tickCount+partial)/12)/30+.5F;return f*f+f;}
 public void setHovered(boolean value){entityData.set(HOVER,value);}
 @Override public void aiStep(){if(!onGround()&&getDeltaMovement().y<0)setDeltaMovement(getDeltaMovement().multiply(1,.6,1));if(entityData.get(TARGET)!=0){charge=Math.min(80,charge+1);LivingEntity target=beamTarget();if(level().isClientSide){level().addParticle(DionaEncounters.SPARK.get(),getX(),getY()+.85+hover(0),getZ(),charged(0),0,0);if(target!=null)getLookControl().setLookAt(target,90,90);}}super.aiStep();}
 @Override protected void customServerAiStep(){if(entityData.get(TARGET)!=0)setDeltaMovement(getDeltaMovement().add(0,(.1-getDeltaMovement().y)*.1,0));super.customServerAiStep();}
 @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource source){return false;}
 @Override public boolean canBeAffected(MobEffectInstance effect){return !effect.is(MobEffects.POISON)&&!effect.is(MobEffects.HARM)&&!effect.is(MobEffects.WITHER)&&!effect.is(ExpansionContent.PURLONITE)&&!effect.is(ExpansionContent.SPORE)&&super.canBeAffected(effect);}
 @Override protected float getSoundVolume(){return .4F;}
 @Override public float getVoicePitch(){return super.getVoicePitch()+2.5F;}
 @Override protected SoundEvent getAmbientSound(){return DionaEncounters.SOUNDS.get("ambient").get();}
 @Override protected SoundEvent getHurtSound(DamageSource source){return DionaEncounters.SOUNDS.get("hurt").get();}
 @Override protected SoundEvent getDeathSound(){return DionaEncounters.SOUNDS.get("death").get();}
 private final class BeamAttack extends Goal{
  private int ticks;
  BeamAttack(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
  @Override public boolean canUse(){return getTarget()!=null&&getTarget().isAlive();}
  @Override public boolean canContinueToUse(){return canUse()&&distanceToSqr(getTarget())>5;}
  @Override public void start(){ticks=-10;navigation.stop();getLookControl().setLookAt(getTarget(),90,90);}
  @Override public void stop(){entityData.set(TARGET,0);setTarget(null);}
  @Override public boolean requiresUpdateEveryTick(){return true;}
  @Override public void tick(){LivingEntity target=getTarget();if(target==null)return;navigation.stop();getLookControl().setLookAt(target,90,90);if(!getSensing().hasLineOfSight(target)){setTarget(null);return;}if(++ticks==0){entityData.set(TARGET,target.getId());playSound(DionaEncounters.SOUNDS.get("charged").get(),2+charged(0),.8F);}else if(ticks>=80){target.hurt(damageSources().indirectMagic(AlienMiner.this,AlienMiner.this),level().getDifficulty()==Difficulty.HARD?3:1);target.hurt(damageSources().mobAttack(AlienMiner.this),(float)getAttributeValue(Attributes.ATTACK_DAMAGE));playSound(DionaEncounters.SOUNDS.get("attack").get(),1+charged(0),.8F);target.playSound(DionaEncounters.SOUNDS.get("shock").get(),1+charged(0),1);setTarget(null);}}
 }
 private final class SplashBlood extends RandomStrollGoal{
  private boolean found;
  SplashBlood(){super(AlienMiner.this,1,10);}
  @Override public boolean canUse(){if(getTarget()!=null||!navigation.isDone())return false;found=random.nextInt(500)==0&&level().getBlockState(blockPosition().below()).is(MorePlanets.CONTENT.get("diona_surface_rock").get());return found||super.canUse();}
  @Override public boolean canContinueToUse(){return !found&&super.canContinueToUse();}
  @Override public void start(){if(!found){super.start();return;}BlockPos pos=blockPosition().below();if(net.neoforged.neoforge.event.EventHooks.canEntityGrief(level(),AlienMiner.this)&&level().getBlockState(pos).is(MorePlanets.CONTENT.get("diona_surface_rock").get()))level().setBlockAndUpdate(pos,MorePlanets.CONTENT.get("alien_miner_blood").get().defaultBlockState());}
 }
}
