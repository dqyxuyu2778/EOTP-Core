package dev.eotp.moreplanets;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.registries.*;
import dev.eotp.moreplanets.dungeon.*;
/** Native Nibiru animal/golem/spider implementations with original stats and interactions. */
public final class ExtraNibiruMobs {
 private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");
 public static final DeferredHolder<EntityType<?>,EntityType<Squid>> TERRASQUID=TYPES.register("terrasquid",()->EntityType.Builder.of(Squid::new,MobCategory.WATER_CREATURE).sized(.8F,.8F).build("moreplanets:terrasquid"));
 public static final DeferredHolder<EntityType<?>,EntityType<TerrastoneGolem>> GOLEM=TYPES.register("terrastone_golem",()->EntityType.Builder.of(TerrastoneGolem::new,MobCategory.CREATURE).sized(1.2F,2.3F).eyeHeight(2.05F).build("moreplanets:terrastone_golem"));
 public static final DeferredHolder<EntityType<?>,EntityType<Zergius>> ZERGIUS=TYPES.register("zergius",()->EntityType.Builder.of(Zergius::new,MobCategory.MONSTER).sized(.6F,.6F).eyeHeight(.45F).build("moreplanets:zergius"));
 public static final DeferredHolder<EntityType<?>,EntityType<Shlime>> SHLIME=TYPES.register("shlime",()->EntityType.Builder.of(Shlime::new,MobCategory.CREATURE).sized(.675F,.9F).build("moreplanets:shlime"));
 public static final DeferredHolder<net.minecraft.sounds.SoundEvent,net.minecraft.sounds.SoundEvent> SHLIME_HURT=sound("shlime_hurt"),SHLIME_DEATH=sound("shlime_death");
 private static DeferredHolder<net.minecraft.sounds.SoundEvent,net.minecraft.sounds.SoundEvent> sound(String name){return ExpansionContent.SOUNDS.register(name,()->net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("moreplanets",name)));}
 public static final class TerrastoneGolem extends IronGolem {
  private int swing;
  public TerrastoneGolem(EntityType<? extends IronGolem> type,Level level){super(type,level);}
  @Override protected void registerGoals(){goalSelector.addGoal(1,new MeleeAttackGoal(this,1,true));goalSelector.addGoal(2,new MoveTowardsTargetGoal(this,.9,32));goalSelector.addGoal(4,new MoveTowardsRestrictionGoal(this,1));goalSelector.addGoal(6,new WaterAvoidingRandomStrollGoal(this,.6));goalSelector.addGoal(7,new LookAtPlayerGoal(this,Player.class,6));goalSelector.addGoal(8,new RandomLookAroundGoal(this));goalSelector.addGoal(8,new PlanetAnimals.StormShelter(this,1.5));targetSelector.addGoal(2,new HurtByTargetGoal(this));targetSelector.addGoal(3,new NearestAttackableTargetGoal<>(this,Mob.class,10,false,true,e->e instanceof Enemy));}
  @Override public boolean canAttackType(EntityType<?> type){return type!=EntityType.PLAYER;}
  @Override public net.minecraft.world.entity.Crackiness.Level getCrackiness(){return net.minecraft.world.entity.Crackiness.Level.NONE;}
  @Override protected InteractionResult mobInteract(Player player,InteractionHand hand){return InteractionResult.PASS;}
  @Override public void aiStep(){if(swing>0)swing--;super.aiStep();}
  @Override public boolean doHurtTarget(Entity target){swing=10;level().broadcastEntityEvent(this,(byte)4);boolean hit=target.hurt(damageSources().mobAttack(this),12+random.nextInt(12));if(hit){target.setDeltaMovement(target.getDeltaMovement().add(0,.4000000059604645,0));if(level() instanceof ServerLevel server)net.minecraft.world.item.enchantment.EnchantmentHelper.doPostAttackEffects(server,target,damageSources().mobAttack(this));}playSound(net.minecraft.sounds.SoundEvents.IRON_GOLEM_ATTACK,1,1);return hit;}
  @Override public int getAttackAnimationTick(){return swing;}
  @Override public void handleEntityEvent(byte id){if(id==4)swing=10;super.handleEntityEvent(id);}
  @Override public boolean hurt(DamageSource source,float amount){if(level() instanceof ServerLevel server&&getHealth()>0&&hurtTime==0)server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,DungeonContent.block("terrastone").defaultBlockState()),getX(),getY()+1.5,getZ(),40,getBbWidth()/6,0,getBbWidth()/6,.05);return super.hurt(source,amount);}
 }
 private static void attributes(EntityAttributeCreationEvent event){event.put(SHLIME.get(),Rabbit.createAttributes().add(Attributes.MAX_HEALTH,10).add(Attributes.MOVEMENT_SPEED,.30000001192092896).build());event.put(TERRASQUID.get(),Squid.createAttributes().build());event.put(GOLEM.get(),IronGolem.createAttributes().add(Attributes.MAX_HEALTH,50).add(Attributes.MOVEMENT_SPEED,.25).build());event.put(ZERGIUS.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,10).add(Attributes.ATTACK_DAMAGE,2.5).add(Attributes.FOLLOW_RANGE,10).build());}
 private static void placement(RegisterSpawnPlacementsEvent event){var op=RegisterSpawnPlacementsEvent.Operation.REPLACE;event.register(SHLIME.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(t,l,r,p,random)->(l.getBlockState(p.below()).is(MorePlanets.CONTENT.get("infected_grass_block").get())||l.getBlockState(p.below()).is(MorePlanets.CONTENT.get("green_vein_grass_block").get()))&&l.getRawBrightness(p,0)>8,op);event.register(TERRASQUID.get(),SpawnPlacementTypes.IN_WATER,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(t,l,r,p,random)->l.getBlockState(p.below()).is(PlanetFluids.ALL.get("purified_water_fluid").block.get()),op);event.register(GOLEM.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Mob::checkMobSpawnRules,op);event.register(ZERGIUS.get(),SpawnPlacementTypes.NO_RESTRICTIONS,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(t,l,r,p,random)->l.getDifficulty()!=Difficulty.PEACEFUL,op);}
 public static void register(IEventBus bus){TYPES.register(bus);bus.addListener(ExtraNibiruMobs::attributes);bus.addListener(ExtraNibiruMobs::placement);egg("shlime",SHLIME,15198183,0x97452e);egg("terrasquid",TERRASQUID,0x6a98bb,0x6ddbd2);egg("terrastone_golem",GOLEM,0x654e53,0x658238);egg("zergius",ZERGIUS,0xb0b07c,0x79ef33);}
 private static void egg(String name,java.util.function.Supplier<? extends EntityType<? extends Mob>> type,int base,int spots){MorePlanets.ITEMS.register(name+"_spawn_egg",()->new DeferredSpawnEggItem(type,base,spots,new Item.Properties()));}
}
