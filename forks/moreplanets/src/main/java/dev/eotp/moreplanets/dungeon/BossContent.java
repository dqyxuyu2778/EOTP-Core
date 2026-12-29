package dev.eotp.moreplanets.dungeon;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;
import dev.eotp.moreplanets.MorePlanets;

public final class BossContent {
 private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");
 public static final DeferredHolder<EntityType<?>,EntityType<PurloniteBoss>> PURLONITE=entity("infected_purlonite_slime_boss",PurloniteBoss::new,1.01F,1.01F,true);
 public static final DeferredHolder<EntityType<?>,EntityType<CheeseBoss>> CHEESE=entity("cheese_cube_eye_boss",CheeseBoss::new,1.8F,2,true);
 public static final DeferredHolder<EntityType<?>,EntityType<VeinBoss>> VEIN=entity("vein_floater",VeinBoss::new,16,16,true);
 public static final DeferredHolder<EntityType<?>,EntityType<VeinBoss>> MINI_VEIN=entity("mini_vein_floater",VeinBoss::new,3,8.2F,true);
 public static final DeferredHolder<EntityType<?>,EntityType<PurloniteTentacle>> TENTACLE=entity("infected_purlonite_tentacle",PurloniteTentacle::new,.55F,2,false);
 public static final DeferredHolder<EntityType<?>,EntityType<BossMinions.Worm>> WORM=entity("infected_purlonite_worm",BossMinions.Worm::new,.4F,.3F,false);
 public static final DeferredHolder<EntityType<?>,EntityType<AlbetiusWorm>> ALBETIUS_WORM=entity("albetius_worm",AlbetiusWorm::new,.4F,.1F,false);
 public static final DeferredHolder<EntityType<?>,EntityType<BossMinions.SlimeMinion>> SLIME_MINION=entity("infected_purlonite_slime_minion",BossMinions.SlimeMinion::new,.52F,.52F,false);
 public static final DeferredHolder<EntityType<?>,EntityType<BossMinions.Floater>> CHEESE_FLOATER=entity("cheese_floater",BossMinions.Floater::new,.8F,1.7F,false);
 public static final DeferredHolder<EntityType<?>,EntityType<BossMinions.Floater>> VEIN_MINION=entity("vein_floater_minion",BossMinions.Floater::new,.8F,1.7F,false);
 public static final DeferredHolder<EntityType<?>,EntityType<BossProjectile>> CHEESE_SPORE=entity("cheese_spore",BossProjectile::new,1,1,false);
 public static final DeferredHolder<EntityType<?>,EntityType<BossProjectile>> SMALL_CHEESE_SPORE=entity("small_cheese_spore",BossProjectile::new,.3125F,.3125F,false);
 public static final DeferredHolder<EntityType<?>,EntityType<BossProjectile>> VEIN_BALL=entity("vein_ball",BossProjectile::new,.3125F,.3125F,false);
 private static <T extends Entity> DeferredHolder<EntityType<?>,EntityType<T>> entity(String name,EntityType.EntityFactory<T> factory,float width,float height,boolean boss) {
  return TYPES.register(name,()->{var builder=EntityType.Builder.of(factory,name.endsWith("spore")||name.equals("vein_ball")||name.endsWith("tentacle")?MobCategory.MISC:MobCategory.MONSTER).sized(width,height).clientTrackingRange(boss?16:8).updateInterval(1);if(boss)builder.fireImmune();return builder.build("moreplanets:"+name);});
 }
 public static final DeferredHolder<EntityType<?>,EntityType<PurloniteSpider>> PURLONITE_SPIDER=entity("infected_purlonite_spider",PurloniteSpider::new,.9F,.6F,false);
 public static final DeferredHolder<EntityType<?>,EntityType<Juicer>> JUICER=entity("juicer",Juicer::new,.95F,.6F,false);
 private static void attributes(EntityAttributeCreationEvent event) {
  event.put(PURLONITE_SPIDER.get(),Spider.createAttributes().add(Attributes.MAX_HEALTH,15).build());
  event.put(JUICER.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.MOVEMENT_SPEED,.30000001192092896).add(Attributes.ATTACK_DAMAGE,2).build());
  event.put(PURLONITE.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,500).add(Attributes.ATTACK_DAMAGE,12).add(Attributes.FOLLOW_RANGE,512).add(Attributes.KNOCKBACK_RESISTANCE,1).build());
  event.put(CHEESE.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,750).add(Attributes.MOVEMENT_SPEED,15).add(Attributes.FOLLOW_RANGE,100).add(Attributes.KNOCKBACK_RESISTANCE,1).build());
  for(var type:java.util.List.of(VEIN,MINI_VEIN))event.put(type.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,type==VEIN?1000:750).add(Attributes.MOVEMENT_SPEED,0).add(Attributes.KNOCKBACK_RESISTANCE,1).build());
  event.put(WORM.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,15).add(Attributes.MOVEMENT_SPEED,.25).add(Attributes.ATTACK_DAMAGE,2).build());
  event.put(ALBETIUS_WORM.get(),Silverfish.createAttributes().add(Attributes.MAX_HEALTH,10).add(Attributes.MOVEMENT_SPEED,.25).add(Attributes.ATTACK_DAMAGE,1).build());
  event.put(SLIME_MINION.get(),Mob.createMobAttributes().add(Attributes.ATTACK_DAMAGE).build());
  event.put(CHEESE_FLOATER.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,25).add(Attributes.ATTACK_DAMAGE,8).add(Attributes.FOLLOW_RANGE,48).add(Attributes.MOVEMENT_SPEED,.23000000417232513).build());
  event.put(VEIN_MINION.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.ATTACK_DAMAGE,10).add(Attributes.FOLLOW_RANGE,48).add(Attributes.MOVEMENT_SPEED,.23000000417232513).build());
 }
 public static void register(IEventBus bus) {DionaInfestation.register();MorePlanets.ITEMS.register("juicer_spawn_egg",()->new DeferredSpawnEggItem(JUICER,0x6f5128,0xc48d35,new Item.Properties()));MorePlanets.ITEMS.register("infected_purlonite_slime_boss_spawn_egg",()->new DeferredSpawnEggItem(PURLONITE,0x3b3247,0x5b136e,new Item.Properties()));MorePlanets.ITEMS.register("cheese_cube_eye_boss_spawn_egg",()->new DeferredSpawnEggItem(CHEESE,0xffda83,0xc22724,new Item.Properties()));MorePlanets.ITEMS.register("vein_floater_spawn_egg",()->new DeferredSpawnEggItem(VEIN,0x84441c,0x4f311c,new Item.Properties()));MorePlanets.ITEMS.register("mini_vein_floater_spawn_egg",()->new DeferredSpawnEggItem(MINI_VEIN,0x84441c,0x4f311c,new Item.Properties()));MorePlanets.ITEMS.register("infected_purlonite_worm_spawn_egg",()->new DeferredSpawnEggItem(WORM,0x665092,0x936fd5,new Item.Properties()));MorePlanets.ITEMS.register("albetius_worm_spawn_egg",()->new DeferredSpawnEggItem(ALBETIUS_WORM,0x8973c4,0x342659,new Item.Properties()));MorePlanets.ITEMS.register("infected_purlonite_slime_minion_spawn_egg",()->new DeferredSpawnEggItem(SLIME_MINION,0x3b3247,0x5b136e,new Item.Properties()));MorePlanets.ITEMS.register("cheese_floater_spawn_egg",()->new DeferredSpawnEggItem(CHEESE_FLOATER,0xffda83,0x1326c9,new Item.Properties()));MorePlanets.ITEMS.register("vein_floater_minion_spawn_egg",()->new DeferredSpawnEggItem(VEIN_MINION,0x84441c,0x4f311c,new Item.Properties())); TYPES.register(bus);bus.addListener(BossContent::attributes);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(BossContent::split); }
 private static void split(MobSplitEvent event) {
  if(event.getParent() instanceof PurloniteBoss)event.setCanceled(true);
  else if(event.getParent() instanceof BossMinions.SlimeMinion parent) {
   event.getChildren().clear();int count=8+parent.getRandom().nextInt(8);
   for(int k=0;k<count;k++) { var child=SLIME_MINION.get().create(parent.level());if(child!=null) { child.setSize(parent.getSize()/2,true);child.moveTo(parent.getX()+(k%2-.5)*parent.getSize()/4,parent.getY()+.5,parent.getZ()+(k/2F-.5)*parent.getSize()/4,parent.getRandom().nextFloat()*360,0);event.getChildren().add(child); } }
  }
 }
}
