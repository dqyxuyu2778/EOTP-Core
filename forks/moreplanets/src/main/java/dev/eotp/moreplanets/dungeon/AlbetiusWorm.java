package dev.eotp.moreplanets.dungeon;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.*;
/** Original Albetius hide/reinforcement encounter through native silverfish lifecycle. */
public final class AlbetiusWorm extends Silverfish {
 private DionaInfestation.WakeGoal friends;
 public AlbetiusWorm(EntityType<? extends Silverfish> type,Level level){super(type,level);}
 @Override protected void registerGoals(){friends=new DionaInfestation.WakeGoal(this);goalSelector.addGoal(1,new FloatGoal(this));goalSelector.addGoal(3,friends);goalSelector.addGoal(4,new MeleeAttackGoal(this,1,false));goalSelector.addGoal(5,new DionaInfestation.MergeGoal(this));targetSelector.addGoal(1,new HurtByTargetGoal(this).setAlertOthers());targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));}
 @Override public boolean hurt(DamageSource source,float amount){if(!isInvulnerableTo(source)&&(source.getEntity()!=null||source.is(net.minecraft.tags.DamageTypeTags.ALWAYS_TRIGGERS_SILVERFISH))&&friends!=null)friends.notifyHurt();return super.hurt(source,amount);}
 @Override public float getWalkTargetValue(BlockPos pos,LevelReader level){return DionaInfestation.isHost(level.getBlockState(pos.below()))?10:super.getWalkTargetValue(pos,level);}
}
