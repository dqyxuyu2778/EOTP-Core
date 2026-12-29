package dev.eotp.moreplanets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import dev.eotp.moreplanets.dungeon.NibiruMobs;
/** Original Zergius flight probes, acceleration, strafe and 16-tick contact attack. */
public final class Zergius extends FlyingMob implements Enemy {
 public float wingRotation,destPos,oFlapSpeed,oFlap;private float wingRotDelta=1;
 public Zergius(EntityType<? extends Zergius> type,Level level){super(type,level);moveControl=new FlightControl();xpReward=5;}
 @Override protected void registerGoals(){goalSelector.addGoal(3,new RandomFly());goalSelector.addGoal(4,new Attack());targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));}
 @Override public void aiStep(){super.aiStep();oFlap=wingRotation;oFlapSpeed=destPos;destPos=Mth.clamp(destPos+(onGround()?-1:4)*.3F,0,1);if(!onGround()&&wingRotDelta<1)wingRotDelta=1;wingRotDelta*=.9F;if(!onGround()&&getDeltaMovement().y<0)setDeltaMovement(getDeltaMovement().multiply(1,.6,1));wingRotation+=wingRotDelta*2;}
 @Override public boolean canBeAffected(MobEffectInstance effect){return !effect.is(ExpansionContent.SPORE)&&super.canBeAffected(effect);}
 @Override public boolean doHurtTarget(Entity entity){boolean hit=super.doHurtTarget(entity);if(hit)NibiruMobs.infect(entity);return hit;}
 @Override protected SoundEvent getAmbientSound(){return SoundEvents.SILVERFISH_AMBIENT;}
 @Override protected SoundEvent getHurtSound(DamageSource source){return SoundEvents.SILVERFISH_HURT;}
 @Override protected SoundEvent getDeathSound(){return SoundEvents.SILVERFISH_DEATH;}
 @Override public boolean shouldDespawnInPeaceful(){return true;}
 private boolean clear(Vec3 target,double distance){Vec3 offset=target.subtract(position());double length=offset.length();double reach=Math.min(distance,length);Vec3 unit=offset.normalize();for(double step=.5;step<reach;step++)if(!level().noCollision(this,getBoundingBox().move(unit.scale(step))))return false;return level().noCollision(this,getBoundingBox().move(unit.scale(reach)));}
 private final class FlightControl extends MoveControl {
  private int cooldown;FlightControl(){super(Zergius.this);}
  @Override public void tick(){if(operation!=Operation.MOVE_TO||cooldown-->0)return;cooldown+=random.nextInt(5)+2;Vec3 target=new Vec3(wantedX,wantedY,wantedZ),delta=target.subtract(position());setDeltaMovement(getDeltaMovement().add(delta.normalize().scale(.1)));setYRot(-(float)Math.atan2(delta.x,delta.z)*Mth.RAD_TO_DEG);yBodyRot=getYRot();if(random.nextInt(2)==0){float strafe=random.nextFloat()*.4F-.2F;setDeltaMovement(getDeltaMovement().add(strafe*Mth.cos(getYRot()*Mth.DEG_TO_RAD),0,strafe*Mth.sin(getYRot()*Mth.DEG_TO_RAD)));}if(!clear(target,1)||delta.length()<.3)operation=Operation.WAIT;}
 }
 private final class RandomFly extends Goal {
  RandomFly(){setFlags(EnumSet.of(Flag.MOVE));}
  @Override public boolean canUse(){return !moveControl.hasWanted();}
  @Override public boolean canContinueToUse(){return false;}
  @Override public void start(){for(double distance:new double[]{6,2})if(go(new Vec3((random.nextDouble()*2-1)*distance,(random.nextDouble()*2-1.1)*distance,(random.nextDouble()*2-1)*distance)))return;var dirs=new ArrayList<>(List.of(Direction.values()));net.minecraft.Util.shuffle(dirs,random);for(Direction direction:dirs)if(go(Vec3.atLowerCornerOf(direction.getNormal()).scale(random.nextDouble())))return;}
  private boolean go(Vec3 offset){Vec3 target=position().add(offset);if(!clear(target,1))return false;moveControl.setWantedPosition(target.x,target.y,target.z,1);return true;}
 }
 private final class Attack extends Goal {
  private int cooldown;Attack(){setFlags(EnumSet.of(Flag.LOOK));}
  @Override public boolean canUse(){if(cooldown>0)cooldown--;return getTarget()!=null&&getTarget().isAlive();}
  @Override public boolean canContinueToUse(){return getTarget()!=null&&getTarget().isAlive();}
  @Override public boolean requiresUpdateEveryTick(){return true;}
  @Override public void tick(){if(cooldown>0)cooldown--;var target=getTarget();if(target==null)return;double distance=distanceTo(target);if(cooldown<=0&&distance<getBbWidth()+target.getBbWidth()){doHurtTarget(target);cooldown=16;}if(clear(target.position(),1))moveControl.setWantedPosition(target.getX(),target.getY(),target.getZ(),1.5);}
 }
}
