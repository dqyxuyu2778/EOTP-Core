package dev.eotp.moreplanets.dungeon;

import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.sounds.*;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.*;

/** Shared original 200-tick death sequence, now using native packets and boss bars. */
public final class BossRuntime {
 private final LivingEntity owner;
 public final ServerBossEvent bar;
 public BossRuntime(LivingEntity owner) { this.owner=owner;bar=new ServerBossEvent(owner.getDisplayName(),BossEvent.BossBarColor.BLUE,BossEvent.BossBarOverlay.PROGRESS); }
 public void update() { bar.setName(owner.getDisplayName());bar.setProgress(Math.max(0,owner.getHealth()/owner.getMaxHealth())); }
 public void death(int ticks,int xp,String key,Runnable finish) {
  if(!(owner.level() instanceof ServerLevel level))return;
  if(ticks>=180)level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,owner.getX(),owner.getY()+owner.getBbHeight()/2,owner.getZ(),1,owner.getBbWidth()/3,owner.getBbHeight()/3,owner.getBbWidth()/3,0);
  if(ticks>=180&&ticks%5==0)level.playSound(null,owner.blockPosition(),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.HOSTILE,4,1);
  if(ticks==40)level.playSound(null,owner.blockPosition(),SoundEvents.ENDER_DRAGON_DEATH,SoundSource.HOSTILE,4,.9F);
  if(ticks>150&&ticks%5==0)ExperienceOrb.award(level,owner.position(),xp);
  if(ticks==200) {
   ExperienceOrb.award(level,owner.position(),xp);
   if(!key.isEmpty())owner.spawnAtLocation(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("moreplanets",key)));
   if(owner.getPersistentData().contains("DungeonSpawner") && level.getBlockEntity(BlockPos.of(owner.getPersistentData().getLong("DungeonSpawner"))) instanceof DungeonSpawner spawner)spawner.defeated(owner);
   finish.run();bar.removeAllPlayers();owner.discard();
  }
 }
}
