package dev.eotp.moreplanets;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.registries.*;
import dev.eotp.moreplanets.dungeon.DungeonContent;
/** Original planetary food chains using native animal breeding, movement, drops and interactions. */
public final class PlanetAnimals {
 private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");
 public static final DeferredHolder<EntityType<?>,EntityType<PlanetCow>> INFECTED_COW=type("infected_cow",PlanetCow::new,MobCategory.CREATURE,.9F,1.4F),CHEESE_COW=type("cheese_cow",PlanetCow::new,MobCategory.CREATURE,.9F,1.4F);
 public static final DeferredHolder<EntityType<?>,EntityType<InfectedChicken>> CHICKEN=type("infected_chicken",InfectedChicken::new,MobCategory.CREATURE,.4F,.7F);
 public static final DeferredHolder<EntityType<?>,EntityType<InfectedSquid>> SQUID=type("infected_squid",InfectedSquid::new,MobCategory.WATER_CREATURE,.8F,.8F);
 public static final DeferredHolder<EntityType<?>,EntityType<InfectedSnowman>> SNOWMAN=type("infected_snowman",InfectedSnowman::new,MobCategory.MONSTER,.7F,1.725F);
 private static <T extends Entity> DeferredHolder<EntityType<?>,EntityType<T>> type(String name,EntityType.EntityFactory<T> factory,MobCategory category,float width,float height){return TYPES.register(name,()->EntityType.Builder.of(factory,category).sized(width,height).clientTrackingRange(8).build("moreplanets:"+name));}
 static Item item(String name){return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("moreplanets",name));}
 static boolean immune(MobEffectInstance effect){return effect.is(ExpansionContent.SPORE);}
 public static final class PlanetCow extends Cow {
  public PlanetCow(EntityType<? extends Cow> type,Level level){super(type,level);}
  private boolean cheese(){return getType()==CHEESE_COW.get();}
  @Override protected void registerGoals(){goalSelector.addGoal(0,new FloatGoal(this));goalSelector.addGoal(1,new PanicGoal(this,2));goalSelector.addGoal(2,new BreedGoal(this,1));goalSelector.addGoal(3,new TemptGoal(this,1.25,Ingredient.of(item(cheese()?"cheese_milk_curd":"infected_wheat")),false));goalSelector.addGoal(4,new FollowParentGoal(this,1.25));goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,1));goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,6));goalSelector.addGoal(7,new RandomLookAroundGoal(this));if(!cheese())goalSelector.addGoal(7,new StormShelter(this,1.5));}
  @Override public Cow getBreedOffspring(ServerLevel level,AgeableMob other){return (cheese()?CHEESE_COW:INFECTED_COW).get().create(level);}
  @Override public boolean isFood(ItemStack stack){return cheese()?stack.is(item("cheese_milk_curd")):super.isFood(stack);}
  @Override public boolean canBeAffected(MobEffectInstance effect){return (cheese()||!immune(effect))&&super.canBeAffected(effect);}
  @Override public InteractionResult mobInteract(Player player,InteractionHand hand){ItemStack stack=player.getItemInHand(hand);if(cheese()&&stack.is(Items.BUCKET)&&!isBaby()){player.playSound(SoundEvents.COW_MILK,1,1);player.setItemInHand(hand,ItemUtils.createFilledResult(stack,player,new ItemStack(PlanetFluids.ALL.get("cheese_milk_fluid").bucket.get())));return InteractionResult.sidedSuccess(level().isClientSide);}return super.mobInteract(player,hand);}
 }
 public static final class InfectedChicken extends Chicken {
  public InfectedChicken(EntityType<? extends Chicken> type,Level level){super(type,level);}
  @Override protected void registerGoals(){goalSelector.addGoal(0,new FloatGoal(this));goalSelector.addGoal(2,new BreedGoal(this,1));goalSelector.addGoal(3,new TemptGoal(this,1,Ingredient.of(item("infected_wheat_seeds"),item("infected_melon_seeds")),false));goalSelector.addGoal(4,new MeleeAttackGoal(this,1,true));goalSelector.addGoal(4,new FollowParentGoal(this,1.1));goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,1));goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,6));goalSelector.addGoal(7,new RandomLookAroundGoal(this));goalSelector.addGoal(7,new StormShelter(this,1.5));targetSelector.addGoal(1,new HurtByTargetGoal(this));}
  @Override public Chicken getBreedOffspring(ServerLevel level,AgeableMob other){return CHICKEN.get().create(level);}
  @Override public boolean isFood(ItemStack stack){return stack.is(item("infected_wheat_seeds"));}
  @Override public boolean canBeAffected(MobEffectInstance effect){return !immune(effect)&&super.canBeAffected(effect);}
  @Override public boolean doHurtTarget(Entity target){boolean hit=super.doHurtTarget(target);if(hit&&!isBaby()&&target instanceof LivingEntity living)living.addEffect(new MobEffectInstance(ExpansionContent.SPORE,40));return hit;}
  @Override public ItemEntity spawnAtLocation(ItemLike item){return super.spawnAtLocation(item==Items.EGG?item("infected_egg"):item);}
 }
 public static final class InfectedSquid extends Squid {
  public InfectedSquid(EntityType<? extends Squid> type,Level level){super(type,level);}
  @Override public boolean canBeAffected(MobEffectInstance effect){return !immune(effect)&&super.canBeAffected(effect);}
 }
 public static final class InfectedSnowman extends AbstractGolem implements RangedAttackMob {
  public InfectedSnowman(EntityType<? extends InfectedSnowman> type,Level level){super(type,level);xpReward=5;}
  @Override protected void registerGoals(){goalSelector.addGoal(1,new RangedAttackGoal(this,1.25,20,10));goalSelector.addGoal(2,new WaterAvoidingRandomStrollGoal(this,1));goalSelector.addGoal(3,new LookAtPlayerGoal(this,Player.class,6));goalSelector.addGoal(4,new RandomLookAroundGoal(this));targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Mob.class,10,true,false,e->e instanceof Enemy));targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));}
  @Override public boolean canBeAffected(MobEffectInstance effect){return !immune(effect)&&super.canBeAffected(effect);}
  @Override public boolean isSensitiveToWater(){return true;}
  @Override public boolean removeWhenFarAway(double distance){return true;}
  @Override public void aiStep(){super.aiStep();if(level().isClientSide)return;if(level().getBiome(blockPosition()).value().getTemperature(blockPosition())>1)hurt(damageSources().onFire(),1);if(!net.neoforged.neoforge.event.EventHooks.canEntityGrief(level(),this))return;var snow=DungeonContent.block("infected_snow_layer").defaultBlockState();for(int i=0;i<4;i++){BlockPos pos=BlockPos.containing(getX()+(i%2*2-1)*.25,getY(),getZ()+(i/2%2*2-1)*.25);if(level().isEmptyBlock(pos)&&level().getBiome(pos).value().getTemperature(pos)<.8F&&snow.canSurvive(level(),pos))level().setBlockAndUpdate(pos,snow);}}
  @Override public void performRangedAttack(LivingEntity target,float power){var ball=PlanetSnowballs.INFECTED_TYPE.get().create(level());ball.setOwner(this);ball.setPos(getX(),getEyeY()-.1,getZ());double x=target.getX()-getX(),z=target.getZ()-getZ();ball.shoot(x,target.getEyeY()-1.1-ball.getY()+Math.sqrt(x*x+z*z)*.2,z,1.6F,12);playSound(SoundEvents.SNOW_GOLEM_SHOOT,1,1/(random.nextFloat()*.4F+.8F));level().addFreshEntity(ball);}
 }
 static final class StormShelter extends Goal {
  private final PathfinderMob mob;private final double speed;private Vec3 target;
  StormShelter(PathfinderMob mob,double speed){this.mob=mob;this.speed=speed;setFlags(java.util.EnumSet.of(Flag.MOVE));}
  @Override public boolean canUse(){if(!mob.level().isThundering()||!mob.level().canSeeSky(mob.blockPosition()))return false;for(int i=0;i<10;i++){BlockPos pos=mob.blockPosition().offset(mob.getRandom().nextInt(20)-10,mob.getRandom().nextInt(6)-3,mob.getRandom().nextInt(20)-10);if(!mob.level().canSeeSky(pos)&&mob.getWalkTargetValue(pos)<0){target=Vec3.atBottomCenterOf(pos);return true;}}return false;}
  @Override public void start(){mob.getNavigation().moveTo(target.x,target.y,target.z,speed);}
  @Override public boolean canContinueToUse(){return !mob.getNavigation().isDone();}
 }
 private static void attributes(EntityAttributeCreationEvent event){event.put(INFECTED_COW.get(),Cow.createAttributes().build());event.put(CHEESE_COW.get(),Cow.createAttributes().build());event.put(CHICKEN.get(),Chicken.createAttributes().add(Attributes.ATTACK_DAMAGE,2).build());event.put(SQUID.get(),Squid.createAttributes().build());event.put(SNOWMAN.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,15).add(Attributes.MOVEMENT_SPEED,.20000000298023224).build());}
 private static void spawns(RegisterSpawnPlacementsEvent event){var op=RegisterSpawnPlacementsEvent.Operation.REPLACE;for(var type:java.util.List.of(INFECTED_COW,CHICKEN))event.register(type.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(t,l,r,p,random)->(l.getBlockState(p.below()).is(DungeonContent.block("infected_grass_block"))||l.getBlockState(p.below()).is(DungeonContent.block("green_vein_grass_block")))&&l.getRawBrightness(p,0)>8,op);event.register(CHEESE_COW.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(t,l,r,p,random)->l.getBlockState(p.below()).is(DungeonContent.block("cheese_grass_block"))&&l.getRawBrightness(p,0)>8,op);event.register(SQUID.get(),SpawnPlacementTypes.IN_WATER,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,WaterAnimal::checkSurfaceWaterAnimalSpawnRules,op);event.register(SNOWMAN.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(t,l,r,p,random)->l.getDifficulty()!=Difficulty.PEACEFUL&&l.canSeeSky(p),op);}
 public static void register(IEventBus bus){TYPES.register(bus);bus.addListener(PlanetAnimals::attributes);bus.addListener(PlanetAnimals::spawns);egg("cheese_cow",CHEESE_COW,0x6c541c,0xffe3a0);egg("infected_cow",INFECTED_COW,0x5f3b24,0x424242);egg("infected_chicken",CHICKEN,0x94776c,0x582313);egg("infected_squid",SQUID,0x461d14,0x8f4d36);egg("infected_snowman",SNOWMAN,0xa46554,0x919191);}
 private static void egg(String name,java.util.function.Supplier<? extends EntityType<? extends Mob>> type,int base,int spots){MorePlanets.ITEMS.register(name+"_spawn_egg",()->new DeferredSpawnEggItem(type,base,spots,new Item.Properties()));}
}
