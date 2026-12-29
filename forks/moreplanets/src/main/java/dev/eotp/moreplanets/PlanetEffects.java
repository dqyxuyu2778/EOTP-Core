package dev.eotp.moreplanets;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
public final class PlanetEffects {
 public static final DeferredHolder<MobEffect,MobEffect> DARK=ExpansionContent.EFFECTS.register("dark_energy",()->new MobEffect(MobEffectCategory.HARMFUL,0x141414){
 @Override public boolean shouldApplyEffectTickThisTick(int duration,int amplifier){int interval=amplifier>=5?0:20>>amplifier;return interval==0||duration%interval==0;}
 @Override public boolean applyEffectTick(LivingEntity entity,int amplifier){if(!entity.level().isClientSide&&!entity.hasEffect(DARK_PROTECTION)){var key=ResourceKey.create(Registries.DAMAGE_TYPE,ResourceLocation.fromNamespaceAndPath("moreplanets","dark_energy"));entity.hurt(new DamageSource(entity.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key)),1);}return true;}
 });
 public static final DeferredHolder<MobEffect,MobEffect> SPORE_PROTECTION=ExpansionContent.EFFECTS.register("infected_spore_protection",()->new Protection(true)),DARK_PROTECTION=ExpansionContent.EFFECTS.register("dark_energy_protection",()->new Protection(false));
 private static final class Protection extends MobEffect {
 private final boolean spore;Protection(boolean spore){super(MobEffectCategory.BENEFICIAL,0xc8c8c8);this.spore=spore;}
 @Override public boolean shouldApplyEffectTickThisTick(int duration,int amplifier){return true;}
 @Override public boolean applyEffectTick(LivingEntity living,int amplifier){living.removeEffect(spore?ExpansionContent.SPORE:DARK);return true;}
 }
 public static void register(){net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(PlanetEffects::environment);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((MobEffectEvent.Applicable event)->{if(event.getEffectInstance().is(ExpansionContent.SPORE)&&event.getEntity().hasEffect(SPORE_PROTECTION)||event.getEffectInstance().is(DARK)&&event.getEntity().hasEffect(DARK_PROTECTION))event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);});net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((MobEffectEvent.Remove event)->{if(event.getCure()!=null&&(event.getEffect().is(SPORE_PROTECTION)||event.getEffect().is(DARK_PROTECTION)))event.setCanceled(true);});}

 private static void environment(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event){
  if(!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player))return;var level=player.serverLevel();if(!PlanetWeather.nibiru(level))return;
  boolean safe=com.st0x0ef.stellaris.common.oxygen.GlobalOxygenManager.getInstance().getOrCreateDimensionManager(level).hasOxygenAt(player.blockPosition());
  if(player.hasEffect(SPORE_PROTECTION)||safe)player.removeEffect(ExpansionContent.SPORE);
  if(player.isCreative()||player.isSpectator()||player.hasEffect(SPORE_PROTECTION)||level.getBiome(player.blockPosition()).unwrapKey().map(k->k.location().getPath().contains("green_vein")).orElse(false))return;
  if(level.isRainingAt(player.blockPosition()))player.addEffect(new MobEffectInstance(ExpansionContent.SPORE,40));
  else if(player.tickCount%128==0&&!safe)player.addEffect(new MobEffectInstance(ExpansionContent.SPORE,80));
 }
}
