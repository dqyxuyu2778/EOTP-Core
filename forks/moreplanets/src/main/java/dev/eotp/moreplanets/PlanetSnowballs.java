package dev.eotp.moreplanets;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
/** Native snowball movement, item particles, dispenser and saved carried stack. */
public final class PlanetSnowballs {
 private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");
 public static final DeferredHolder<EntityType<?>,EntityType<Ball>> INFECTED_TYPE=type("infected_snowball"),PURIFIED_TYPE=type("purified_snowball");
 public static final DeferredItem<BallItem> INFECTED=MorePlanets.ITEMS.register("infected_snowball",()->new BallItem(false)),PURIFIED=MorePlanets.ITEMS.register("purified_snowball",()->new BallItem(true));
 private static DeferredHolder<EntityType<?>,EntityType<Ball>> type(String name){return TYPES.register(name,()->EntityType.Builder.<Ball>of(Ball::new,MobCategory.MISC).sized(.25F,.25F).clientTrackingRange(4).updateInterval(10).build("moreplanets:"+name));}
 public static final class Ball extends Snowball {
  public Ball(EntityType<? extends Snowball> type,Level level){super(type,level);}
  @Override protected Item getDefaultItem(){return getType()==PURIFIED_TYPE.get()?PURIFIED.get():INFECTED.get();}
  @Override protected void onHitEntity(EntityHitResult hit){
   var entity=hit.getEntity();boolean purified=getType()==PURIFIED_TYPE.get();
   if(entity instanceof LivingEntity living&&!(entity instanceof Blaze)&&!purified)living.addEffect(new MobEffectInstance(ExpansionContent.SPORE,100),getOwner());
   entity.hurt(damageSources().thrown(this,getOwner()),entity instanceof Blaze?(purified?10:3):0);
  }
 }
 public static final class BallItem extends SnowballItem {
  private final boolean purified;BallItem(boolean purified){super(new Item.Properties().stacksTo(16));this.purified=purified;}
  private Ball ball(Level level,ItemStack stack){var ball=(purified?PURIFIED_TYPE:INFECTED_TYPE).get().create(level);ball.setItem(stack);return ball;}
  @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
   ItemStack stack=player.getItemInHand(hand);level.playSound(null,player.getX(),player.getY(),player.getZ(),SoundEvents.SNOWBALL_THROW,SoundSource.NEUTRAL,.5F,.4F/(level.random.nextFloat()*.4F+.8F));
   if(!level.isClientSide){var ball=ball(level,stack);ball.setOwner(player);ball.setPos(player.getX(),player.getEyeY()-.1,player.getZ());ball.shootFromRotation(player,player.getXRot(),player.getYRot(),0,1.5F,1);level.addFreshEntity(ball);}
   player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));stack.consume(1,player);return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
  }
  @Override public Projectile asProjectile(Level level,Position pos,ItemStack stack,Direction direction){var ball=ball(level,stack);ball.setPos(pos.x(),pos.y(),pos.z());return ball;}
 }
 public static void register(IEventBus bus){TYPES.register(bus);bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event)->event.enqueueWork(()->{net.minecraft.world.level.block.DispenserBlock.registerProjectileBehavior(INFECTED.get());net.minecraft.world.level.block.DispenserBlock.registerProjectileBehavior(PURIFIED.get());}));}
}
