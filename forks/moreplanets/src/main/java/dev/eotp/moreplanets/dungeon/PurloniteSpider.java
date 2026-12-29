package dev.eotp.moreplanets.dungeon;
import net.minecraft.world.entity.*;import net.minecraft.world.entity.monster.Spider;import net.minecraft.world.level.*;import net.minecraft.world.effect.*;import net.minecraft.world.*;import dev.eotp.moreplanets.ExpansionContent;
public final class PurloniteSpider extends Spider{public PurloniteSpider(EntityType<? extends Spider> type,Level level){super(type,level);}
 @Override public boolean doHurtTarget(Entity target){boolean hit=super.doHurtTarget(target);int seconds=level().getDifficulty()==Difficulty.HARD?15:level().getDifficulty()==Difficulty.NORMAL?7:0;if(hit&&seconds>0&&target instanceof LivingEntity living)living.addEffect(new MobEffectInstance(ExpansionContent.PURLONITE,seconds*20),this);return hit;}
 @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level,DifficultyInstance difficulty,MobSpawnType reason,SpawnGroupData data){return data;}}
