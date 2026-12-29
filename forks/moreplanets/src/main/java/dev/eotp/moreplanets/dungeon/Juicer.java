package dev.eotp.moreplanets.dungeon;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageSource;
/** GC Legacy MIT encounter adapter. Venus-brick ceiling behavior is inapplicable to Nibiru. */
public final class Juicer extends Monster {
 public Juicer(EntityType<? extends Juicer> type,Level level){super(type,level);}
 @Override protected void registerGoals(){goalSelector.addGoal(4,new MeleeAttackGoal(this,1,true));goalSelector.addGoal(5,new RandomStrollGoal(this,.8));goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,8));goalSelector.addGoal(6,new RandomLookAroundGoal(this));targetSelector.addGoal(1,new HurtByTargetGoal(this));targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));}
 @Override protected SoundEvent getAmbientSound(){return SoundEvents.SPIDER_AMBIENT;}
 @Override protected SoundEvent getHurtSound(DamageSource source){return SoundEvents.SPIDER_HURT;}
 @Override protected SoundEvent getDeathSound(){return SoundEvents.SPIDER_DEATH;}
 @Override public float getVoicePitch(){return super.getVoicePitch()+.4F;}
 @Override public void makeStuckInBlock(net.minecraft.world.level.block.state.BlockState state,net.minecraft.world.phys.Vec3 motion){if(!state.is(net.minecraft.world.level.block.Blocks.COBWEB))super.makeStuckInBlock(state,motion);}
}
