package dev.eotp.moreplanets.dungeon;

import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import dev.eotp.moreplanets.*;

/** Native undead AI and projectile lifecycle with original Nibiru infection and parasite drops. */
public final class NibiruMobs {
 private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");
 public static final DeferredHolder<EntityType<?>,EntityType<InfectedZombie>> ZOMBIE=mob("infected_zombie",InfectedZombie::new,.6F,1.95F);
 public static final DeferredHolder<EntityType<?>,EntityType<InfectedSkeleton>> SKELETON=mob("infected_skeleton",InfectedSkeleton::new,.6F,1.99F);
 public static final DeferredHolder<EntityType<?>,EntityType<InfectedCreeper>> CREEPER=mob("infected_creeper",InfectedCreeper::new,.6F,1.7F);
 public static final DeferredHolder<EntityType<?>,EntityType<InfectedWorm>> WORM=mob("infected_worm",InfectedWorm::new,.4F,.1F);
 public static final DeferredHolder<EntityType<?>,EntityType<BossMinions.Worm>> GIANT_WORM=mob("giant_worm",BossMinions.Worm::new,1.4F,.3F);
 public static final DeferredHolder<EntityType<?>,EntityType<InfectedArrow>> ARROW_TYPE=TYPES.register("infected_arrow",()->EntityType.Builder.<InfectedArrow>of(InfectedArrow::new,MobCategory.MISC).sized(.5F,.5F).clientTrackingRange(8).build("moreplanets:infected_arrow"));
 public static final DeferredItem<ArrowItem> ARROW=MorePlanets.ITEMS.register("infected_arrow",()->new ArrowItem(new Item.Properties()) {
  @Override public AbstractArrow createArrow(Level level,ItemStack stack,LivingEntity shooter,ItemStack weapon){return new InfectedArrow(level,shooter,stack,weapon);}
  @Override public Projectile asProjectile(Level level,Position pos,ItemStack stack,Direction direction){return new InfectedArrow(level,pos,stack);}
 });
 private static <T extends Mob> DeferredHolder<EntityType<?>,EntityType<T>> mob(String id,EntityType.EntityFactory<T> factory,float width,float height){return TYPES.register(id,()->EntityType.Builder.of(factory,MobCategory.MONSTER).sized(width,height).clientTrackingRange(8).build("moreplanets:"+id));}
 public static void infect(Entity target){if(target instanceof Player player&&!player.isCreative())player.addEffect(new MobEffectInstance(ExpansionContent.SPORE,40));}
 static boolean immune(MobEffectInstance effect){return effect.is(ExpansionContent.SPORE);}
 static void parasites(Mob owner,boolean giant,int count){if(owner.level().isClientSide)return;for(int i=0;i<count;i++){Mob worm=(giant?GIANT_WORM.get():WORM.get()).create(owner.level());if(worm!=null){worm.moveTo(owner.getX(),owner.getY()+owner.getRandom().nextInt(2),owner.getZ(),0,0);owner.level().addFreshEntity(worm);}}}
 public static final class InfectedZombie extends Zombie {
  public InfectedZombie(EntityType<? extends Zombie> type,Level level){super(type,level);}
  @Override public boolean canBeAffected(MobEffectInstance effect){return !immune(effect)&&super.canBeAffected(effect);}
  @Override public boolean doHurtTarget(Entity target){boolean hit=super.doHurtTarget(target);if(hit)infect(target);return hit;}
  @Override protected boolean convertsInWater(){return false;}
  @Override public void die(DamageSource source){if(!isBaby()&&random.nextInt(4)==0)parasites(this,true,1);super.die(source);}
 }
 public static final class InfectedSkeleton extends Skeleton {
  public InfectedSkeleton(EntityType<? extends Skeleton> type,Level level){super(type,level);}
  @Override public boolean canBeAffected(MobEffectInstance effect){return !immune(effect)&&super.canBeAffected(effect);}
  @Override protected void populateDefaultEquipmentSlots(RandomSource random,DifficultyInstance difficulty){super.populateDefaultEquipmentSlots(random,difficulty);setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ExpansionContent.SPACE_BOW.get()));}
  @Override public boolean canFireProjectileWeapon(ProjectileWeaponItem item){return item instanceof BowItem;}
  @Override protected AbstractArrow getArrow(ItemStack ammo,float power,ItemStack weapon){return ProjectileUtil.getMobArrow(this,new ItemStack(ARROW.get()),power,weapon);}
  @Override public void die(DamageSource source){if(random.nextInt(4)==0)parasites(this,false,1);super.die(source);}
 }
 public static final class InfectedCreeper extends Creeper {
  public InfectedCreeper(EntityType<? extends Creeper> type,Level level){super(type,level);}
  @Override public boolean canBeAffected(MobEffectInstance effect){return !immune(effect)&&super.canBeAffected(effect);}
  @Override public void remove(RemovalReason reason){if(!isRemoved()&&reason.shouldDestroy()&&random.nextInt(2)==0)parasites(this,false,4);super.remove(reason);}
 }
 public static final class InfectedWorm extends Silverfish {
  private NibiruInfestation.WakeGoal friends;
  @Override protected void registerGoals(){
   friends=new NibiruInfestation.WakeGoal(this);goalSelector.addGoal(1,new FloatGoal(this));goalSelector.addGoal(3,friends);goalSelector.addGoal(4,new MeleeAttackGoal(this,1,false));goalSelector.addGoal(5,new NibiruInfestation.MergeGoal(this));targetSelector.addGoal(1,new HurtByTargetGoal(this).setAlertOthers());targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
  }
  @Override public boolean hurt(DamageSource source,float amount){if(!isInvulnerableTo(source)&&(source.getEntity()!=null||source.is(net.minecraft.tags.DamageTypeTags.ALWAYS_TRIGGERS_SILVERFISH))&&friends!=null)friends.notifyHurt();return super.hurt(source,amount);}
  @Override public float getWalkTargetValue(BlockPos pos,net.minecraft.world.level.LevelReader level){return NibiruInfestation.isHost(level.getBlockState(pos.below()))?10:0;}

  public InfectedWorm(EntityType<? extends Silverfish> type,Level level){super(type,level);}
  @Override public boolean canBeAffected(MobEffectInstance effect){return !immune(effect)&&super.canBeAffected(effect);}
  @Override public boolean doHurtTarget(Entity target){boolean hit=super.doHurtTarget(target);if(hit)infect(target);return hit;}
 }
 public static final class InfectedArrow extends AbstractArrow {
  public InfectedArrow(EntityType<? extends InfectedArrow> type,Level level){super(type,level);}
  public InfectedArrow(Level level,LivingEntity owner,ItemStack stack,ItemStack weapon){super(ARROW_TYPE.get(),owner,level,stack.copyWithCount(1),weapon);}
  public InfectedArrow(Level level,Position pos,ItemStack stack){super(ARROW_TYPE.get(),pos.x(),pos.y(),pos.z(),level,stack.copyWithCount(1),null);}
  @Override protected ItemStack getDefaultPickupItem(){return new ItemStack(ARROW.get());}
  @Override protected void doPostHurtEffects(LivingEntity target){super.doPostHurtEffects(target);target.addEffect(new MobEffectInstance(ExpansionContent.SPORE,80),getOwner());}
 }
 private static void attributes(EntityAttributeCreationEvent event){
  event.put(ZOMBIE.get(),Zombie.createAttributes().add(Attributes.ATTACK_DAMAGE,3).build());
  event.put(SKELETON.get(),AbstractSkeleton.createAttributes().add(Attributes.MAX_HEALTH,25).add(Attributes.MOVEMENT_SPEED,.25).build());
  event.put(CREEPER.get(),Creeper.createAttributes().add(Attributes.MAX_HEALTH,25).add(Attributes.MOVEMENT_SPEED,.3).build());
  event.put(WORM.get(),Silverfish.createAttributes().build());event.put(GIANT_WORM.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,12).add(Attributes.MOVEMENT_SPEED,.3).build());
 }
 private static void spawns(net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent event){var op=net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE;event.register(ZOMBIE.get(),SpawnPlacementTypes.ON_GROUND,net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Monster::checkMonsterSpawnRules,op);event.register(SKELETON.get(),SpawnPlacementTypes.ON_GROUND,net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Monster::checkMonsterSpawnRules,op);event.register(CREEPER.get(),SpawnPlacementTypes.ON_GROUND,net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Monster::checkMonsterSpawnRules,op);event.register(GIANT_WORM.get(),SpawnPlacementTypes.ON_GROUND,net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Monster::checkMonsterSpawnRules,op);event.register(BossContent.JUICER.get(),SpawnPlacementTypes.ON_GROUND,net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Monster::checkMonsterSpawnRules,op);}
 public static void register(IEventBus bus){NibiruInfestation.register();MorePlanets.ITEMS.register("infected_zombie_spawn_egg",()->new DeferredSpawnEggItem(ZOMBIE,0x4a3732,0x42190f,new Item.Properties()));MorePlanets.ITEMS.register("infected_skeleton_spawn_egg",()->new DeferredSpawnEggItem(SKELETON,0x81360f,0x391e13,new Item.Properties()));MorePlanets.ITEMS.register("infected_creeper_spawn_egg",()->new DeferredSpawnEggItem(CREEPER,0x9f4a28,0x421a10,new Item.Properties()));MorePlanets.ITEMS.register("infected_worm_spawn_egg",()->new DeferredSpawnEggItem(WORM,0x963420,0xa04634,new Item.Properties()));MorePlanets.ITEMS.register("giant_worm_spawn_egg",()->new DeferredSpawnEggItem(GIANT_WORM,0xe08e1f,0xea7015,new Item.Properties()));TYPES.register(bus);bus.addListener(NibiruMobs::attributes);bus.addListener(NibiruMobs::spawns);bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e)->e.enqueueWork(()->net.minecraft.world.level.block.DispenserBlock.registerProjectileBehavior(ARROW.get())));net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((ExplosionEvent.Detonate e)->{
  if(!e.getLevel().isClientSide&&e.getExplosion().getDirectSourceEntity() instanceof InfectedCreeper creeper)for(LivingEntity target:e.getLevel().getEntitiesOfClass(LivingEntity.class,new net.minecraft.world.phys.AABB(creeper.position(),creeper.position()).inflate(e.getExplosion().radius())))target.addEffect(new MobEffectInstance(ExpansionContent.SPORE,creeper.isPowered()?240:120,1));
 });}
}
