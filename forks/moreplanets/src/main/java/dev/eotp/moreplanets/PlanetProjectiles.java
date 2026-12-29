package dev.eotp.moreplanets;
import net.minecraft.core.*;import net.minecraft.core.registries.Registries;import net.minecraft.resources.ResourceLocation;import net.minecraft.sounds.*;import net.minecraft.world.*;import net.minecraft.world.entity.*;import net.minecraft.world.entity.player.Player;import net.minecraft.world.entity.projectile.*;import net.minecraft.world.effect.MobEffectInstance;import net.minecraft.world.item.*;import net.minecraft.world.level.Level;import net.minecraft.world.phys.*;import net.neoforged.bus.api.IEventBus;import net.neoforged.neoforge.registries.*;
/** Native projectiles, with original purlonite bomb and no-gravity arrow behavior. */
public final class PlanetProjectiles {
 private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");
 public static final DeferredHolder<EntityType<?>,EntityType<GravityArrow>> ARROW_ENTITY=TYPES.register("anti_gravity_arrow",()->EntityType.Builder.<GravityArrow>of(GravityArrow::new,MobCategory.MISC).sized(.5F,.5F).clientTrackingRange(4).updateInterval(20).build("moreplanets:anti_gravity_arrow"));
 public static final DeferredHolder<EntityType<?>,EntityType<Bomb>> BOMB_ENTITY=TYPES.register("infected_purlonite_bomb",()->EntityType.Builder.<Bomb>of(Bomb::new,MobCategory.MISC).sized(.25F,.25F).clientTrackingRange(4).updateInterval(10).build("moreplanets:infected_purlonite_bomb"));
 public static final DeferredHolder<SoundEvent,SoundEvent> DESTROY=ExpansionContent.SOUNDS.register("alien_egg_destroyed",()->SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("moreplanets","alien_egg_destroyed")));
 public static final DeferredItem<BombItem> BOMB=MorePlanets.ITEMS.register("infected_purlonite_bomb",BombItem::new);
 public static final DeferredItem<ArrowItem> ARROW=MorePlanets.ITEMS.register("anti_gravity_arrow",()->new ArrowItem(new Item.Properties()){
  @Override public AbstractArrow createArrow(Level level,ItemStack stack,LivingEntity shooter,ItemStack weapon){return new GravityArrow(level,shooter,stack,weapon);}
  @Override public Projectile asProjectile(Level level,Position pos,ItemStack stack,Direction direction){return new GravityArrow(level,pos,stack);}
 });
 public static void register(IEventBus bus){TYPES.register(bus);bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e)->e.enqueueWork(()->{net.minecraft.world.level.block.DispenserBlock.registerProjectileBehavior(ARROW.get());net.minecraft.world.level.block.DispenserBlock.registerProjectileBehavior(BOMB.get());}));}
 public static final class GravityArrow extends AbstractArrow {
  public GravityArrow(EntityType<? extends GravityArrow> type,Level level){super(type,level);setNoGravity(true);}
  public GravityArrow(Level level,LivingEntity owner,ItemStack item,ItemStack weapon){super(ARROW_ENTITY.get(),owner,level,item.copyWithCount(1),weapon);setNoGravity(true);}
  public GravityArrow(Level level,Position pos,ItemStack item){super(ARROW_ENTITY.get(),pos.x(),pos.y(),pos.z(),level,item.copyWithCount(1),null);setNoGravity(true);}
  @Override protected ItemStack getDefaultPickupItem(){return new ItemStack(ARROW.get());}
  @Override public void tick(){setNoGravity(true);super.tick();if(getDeltaMovement().horizontalDistance()<.05)setDeltaMovement(Vec3.ZERO);if(tickCount>=1200)discard();}
  @Override public void playerTouch(Player player){if(!level().isClientSide&&(inGround||getDeltaMovement().horizontalDistance()<.1)&&shakeTime<=0&&tryPickup(player)){player.take(this,1);discard();}}
 }
 public static final class Bomb extends ThrowableItemProjectile {
  public Bomb(EntityType<? extends Bomb> type,Level level){super(type,level);}
  @Override protected Item getDefaultItem(){return BOMB.get();}
  @Override protected void onHit(HitResult hit){super.onHit(hit);if(level().isClientSide)return;if(hit instanceof EntityHitResult entity)entity.getEntity().hurt(damageSources().thrown(this,getOwner()),5);for(var living:level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(2.5)))living.addEffect(new MobEffectInstance(ExpansionContent.PURLONITE,128,1));level().explode(this,getX(),getY(),getZ(),1+random.nextFloat(),false,Level.ExplosionInteraction.MOB);level().playSound(null,blockPosition(),DESTROY.get(),SoundSource.BLOCKS,1.5F,1);discard();}
 }
 public static final class BombItem extends Item implements ProjectileItem {
  BombItem(){super(new Item.Properties().stacksTo(32));}
  @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){var stack=player.getItemInHand(hand);level.playSound(null,player.blockPosition(),SoundEvents.SNOWBALL_THROW,SoundSource.NEUTRAL,.5F,.4F/(level.random.nextFloat()*.4F+.8F));if(!level.isClientSide){var bomb=BOMB_ENTITY.get().create(level);if(bomb!=null){bomb.setOwner(player);bomb.setPos(player.getX(),player.getEyeY()-.1,player.getZ());bomb.shootFromRotation(player,player.getXRot(),player.getYRot(),0,1.5F,1);level.addFreshEntity(bomb);}}player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));stack.consume(1,player);return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);}
  @Override public Projectile asProjectile(Level level,Position pos,ItemStack stack,Direction direction){var bomb=BOMB_ENTITY.get().create(level);bomb.setPos(pos.x(),pos.y(),pos.z());return bomb;}
 }
}
