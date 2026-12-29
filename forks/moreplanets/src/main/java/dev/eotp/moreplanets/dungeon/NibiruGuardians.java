package dev.eotp.moreplanets.dungeon;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.common.*;
import dev.eotp.moreplanets.*;
/** Native guardian navigation, synchronized beam targeting and elder curse timing. */
public final class NibiruGuardians {
 private static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES=DeferredRegister.create(Registries.PARTICLE_TYPE,"moreplanets");
 public static final java.util.function.Supplier<net.minecraft.core.particles.SimpleParticleType> APPEARANCE=PARTICLES.register("infected_guardian_appearance",()->new net.minecraft.core.particles.SimpleParticleType(true));
 private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");
 public static final DeferredHolder<EntityType<?>,EntityType<InfectedGuardian>> GUARDIAN=TYPES.register("infected_guardian",()->EntityType.Builder.of(InfectedGuardian::new,MobCategory.MONSTER).sized(.85F,.85F).clientTrackingRange(8).build("moreplanets:infected_guardian"));
 public static final DeferredHolder<EntityType<?>,EntityType<InfectedElder>> ELDER=TYPES.register("infected_elder_guardian",()->EntityType.Builder.of(InfectedElder::new,MobCategory.MONSTER).sized(1.9975F,1.9975F).clientTrackingRange(10).build("moreplanets:infected_elder_guardian"));
 public static final class InfectedGuardian extends Guardian {
  public InfectedGuardian(EntityType<? extends Guardian> type,Level level){super(type,level);}
  @Override public boolean canBeAffected(MobEffectInstance effect){return !effect.is(ExpansionContent.SPORE)&&super.canBeAffected(effect);}
 }
 public static final class InfectedElder extends ElderGuardian {
  public InfectedElder(EntityType<? extends ElderGuardian> type,Level level){super(type,level);}
  @Override protected void customServerAiStep(){if((tickCount+getId())%1200==0){var level=(net.minecraft.server.level.ServerLevel)level();for(var player:net.minecraft.world.effect.MobEffectUtil.addEffectToPlayersAround(level,this,position(),50,new MobEffectInstance(MobEffects.DIG_SLOWDOWN,6000,2),1200)){level.sendParticles(player,APPEARANCE.get(),true,player.getX(),player.getY(),player.getZ(),1,0,0,0,0);if(!isSilent())player.playNotifySound(net.minecraft.sounds.SoundEvents.ELDER_GUARDIAN_CURSE,net.minecraft.sounds.SoundSource.HOSTILE,1,1);}}if(!hasRestriction())restrictTo(blockPosition(),16);}

  @Override public boolean canBeAffected(MobEffectInstance effect){return !effect.is(ExpansionContent.SPORE)&&super.canBeAffected(effect);}
 }
 private static void attributes(EntityAttributeCreationEvent e){e.put(GUARDIAN.get(),Guardian.createAttributes().build());e.put(ELDER.get(),ElderGuardian.createAttributes().build());}
 private static void spawns(RegisterSpawnPlacementsEvent event){event.register(GUARDIAN.get(),SpawnPlacementTypes.IN_WATER,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Guardian::checkGuardianSpawnRules,RegisterSpawnPlacementsEvent.Operation.REPLACE);}
 public static void register(IEventBus bus){PARTICLES.register(bus);TYPES.register(bus);bus.addListener(NibiruGuardians::attributes);bus.addListener(NibiruGuardians::spawns);MorePlanets.ITEMS.register("infected_guardian_spawn_egg",()->new DeferredSpawnEggItem(GUARDIAN,0x854f40,0x7061c5,new Item.Properties()));MorePlanets.ITEMS.register("infected_elder_guardian_spawn_egg",()->new DeferredSpawnEggItem(ELDER,0x727697,0x292a2e,new Item.Properties()));
 NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post event)->{if(event.getSource().getEntity() instanceof InfectedGuardian||event.getSource().getEntity() instanceof InfectedElder)event.getEntity().addEffect(new MobEffectInstance(ExpansionContent.SPORE,80),event.getSource().getEntity());});
 NeoForge.EVENT_BUS.addListener((MobEffectEvent.Added event)->{if(event.getEffectSource() instanceof InfectedElder&&event.getEffectInstance().is(MobEffects.DIG_SLOWDOWN))event.getEntity().addEffect(new MobEffectInstance(ExpansionContent.SPORE,80,2),event.getEffectSource());});
 }
}
