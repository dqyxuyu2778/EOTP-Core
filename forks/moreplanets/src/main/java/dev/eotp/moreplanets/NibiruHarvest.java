package dev.eotp.moreplanets;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.*;
import net.minecraft.sounds.*;
import net.minecraft.core.particles.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.*;
/** Native crop stages/stems and soil lifecycle with original Nibiru food identities. */
public final class NibiruHarvest {
 private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");
 public static final DeferredHolder<EntityType<?>,EntityType<InfectedEgg>> EGG_TYPE=TYPES.register("infected_egg",()->EntityType.Builder.<InfectedEgg>of(InfectedEgg::new,MobCategory.MISC).sized(.25F,.25F).clientTrackingRange(4).updateInterval(10).build("moreplanets:infected_egg"));
 public static final DeferredBlock<CropBlock> WHEAT=MorePlanets.BLOCKS.register("infected_wheat",()->new CropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)){
 @Override protected ItemLike getBaseSeedId(){return WHEAT_SEEDS.get();}
 @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return state.is(MorePlanets.CONTENT.get("infected_farmland").get());}
 });
 public static final DeferredBlock<StemBlock> STEM=MorePlanets.BLOCKS.register("infected_melon_stem",()->new StemBlock(blockKey("infected_melon"),blockKey("attached_infected_melon_stem"),itemKey("infected_melon_seeds"),BlockBehaviour.Properties.ofFullCopy(Blocks.MELON_STEM)));
 public static final DeferredBlock<AttachedStemBlock> ATTACHED=MorePlanets.BLOCKS.register("attached_infected_melon_stem",()->new AttachedStemBlock(blockKey("infected_melon_stem"),blockKey("infected_melon"),itemKey("infected_melon_seeds"),BlockBehaviour.Properties.ofFullCopy(Blocks.ATTACHED_MELON_STEM)));
 public static final DeferredItem<ItemNameBlockItem> WHEAT_SEEDS=MorePlanets.ITEMS.register("infected_wheat_seeds",()->new ItemNameBlockItem(WHEAT.get(),new Item.Properties())),MELON_SEEDS=MorePlanets.ITEMS.register("infected_melon_seeds",()->new ItemNameBlockItem(STEM.get(),new Item.Properties()));
 public static final DeferredItem<EggItem> EGG=MorePlanets.ITEMS.register("infected_egg",()->new EggItem());
 private static ResourceKey<Block> blockKey(String id){return ResourceKey.create(Registries.BLOCK,ResourceLocation.fromNamespaceAndPath("moreplanets",id));}
 private static ResourceKey<Item> itemKey(String id){return ResourceKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("moreplanets",id));}
 public static final class InfectedEgg extends ThrowableItemProjectile {
  public InfectedEgg(EntityType<? extends InfectedEgg> type,Level level){super(type,level);}
  @Override protected Item getDefaultItem(){return EGG.get();}
  @Override protected void onHitEntity(EntityHitResult hit){super.onHitEntity(hit);hit.getEntity().hurt(damageSources().thrown(this,getOwner()),0);}
  @Override protected void onHit(HitResult hit){super.onHit(hit);if(!level().isClientSide){if(random.nextInt(8)==0){int count=random.nextInt(32)==0?4:1;for(int i=0;i<count;i++){var chicken=PlanetAnimals.CHICKEN.get().create(level());chicken.setAge(-24000);chicken.moveTo(getX(),getY(),getZ(),getYRot(),0);level().addFreshEntity(chicken);}}level().broadcastEntityEvent(this,(byte)3);discard();}}
  @Override public void handleEntityEvent(byte id){if(id==3){for(int i=0;i<8;i++)level().addParticle(new ItemParticleOption(ParticleTypes.ITEM,getItem()),getX(),getY(),getZ(),(random.nextFloat()-.5)*.08,(random.nextFloat()-.5)*.08,(random.nextFloat()-.5)*.08);}else super.handleEntityEvent(id);}
 }
 public static final class EggItem extends net.minecraft.world.item.EggItem {
  public EggItem(){super(new Item.Properties().stacksTo(16));}
  @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){var stack=player.getItemInHand(hand);level.playSound(null,player.getX(),player.getY(),player.getZ(),SoundEvents.EGG_THROW,SoundSource.NEUTRAL,.5F,.4F/(level.random.nextFloat()*.4F+.8F));if(!level.isClientSide){var egg=EGG_TYPE.get().create(level);egg.setOwner(player);egg.setPos(player.getX(),player.getEyeY()-.1,player.getZ());egg.setItem(stack);egg.shootFromRotation(player,player.getXRot(),player.getYRot(),0,1.5F,1);level.addFreshEntity(egg);}player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));stack.consume(1,player);return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);}
  @Override public Projectile asProjectile(Level level,Position pos,ItemStack stack,Direction direction){var egg=EGG_TYPE.get().create(level);egg.setPos(pos.x(),pos.y(),pos.z());egg.setItem(stack);return egg;}
 }
 public static void register(IEventBus bus){MorePlanets.block("infected_farmland",()->new InfectedFarmland(BlockBehaviour.Properties.ofFullCopy(Blocks.FARMLAND)));MorePlanets.block("infected_melon",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.MELON).strength(1)));TYPES.register(bus);NeoForge.EVENT_BUS.addListener(NibiruHarvest::till);bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e)->e.enqueueWork(()->DispenserBlock.registerProjectileBehavior(EGG.get())));}
 private static void till(BlockEvent.BlockToolModificationEvent event){var ctx=event.getContext();if(event.getItemAbility()!=ItemAbilities.HOE_TILL||ctx.getClickedFace()==Direction.DOWN||!ctx.getLevel().isEmptyBlock(ctx.getClickedPos().above()))return;var state=event.getState();if(state.is(MorePlanets.CONTENT.get("infected_grass_block").get())||state.is(MorePlanets.CONTENT.get("green_vein_grass_block").get())||state.is(MorePlanets.CONTENT.get("infected_dirt").get()))event.setFinalState(MorePlanets.CONTENT.get("infected_farmland").get().defaultBlockState());}
    public static final class InfectedFarmland extends FarmBlock {
        public static final MapCodec<FarmBlock> CODEC = simpleCodec(InfectedFarmland::new);
        public InfectedFarmland(Properties props) { super(props); }
        @Override public MapCodec<FarmBlock> codec() { return CODEC; }
        private BlockState dirt() { return MorePlanets.CONTENT.get("infected_dirt").get().defaultBlockState(); }
        private void revert(Entity entity, BlockState state, Level level, BlockPos pos) {
            var replacement = Block.pushEntitiesUp(state, dirt(), level, pos);
            level.setBlockAndUpdate(pos, replacement);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(entity, replacement));
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? defaultBlockState() : dirt();
        }
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!state.canSurvive(level, pos)) revert(null, state, level, pos);
        }
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!level.isAreaLoaded(pos, 4)) return;
            boolean wet = level.isRainingAt(pos.above()) || FarmlandWaterManager.hasBlockWaterTicket(level, pos);
            if (!wet) for (BlockPos water : BlockPos.betweenClosed(pos.offset(-4,0,-4),pos.offset(4,1,4))) {
                if (level.getFluidState(water).getType().isSame(PlanetFluids.ALL.get("infected_water_fluid_mp").source.get()) || level.getFluidState(water).getType().isSame(PlanetFluids.ALL.get("purified_water_fluid").source.get())) { wet = true; break; }
            }
            // Original moisture was binary. Use the native property's endpoints for crop compatibility.
            if (wet) {
                if (state.getValue(MOISTURE) != MAX_MOISTURE) level.setBlock(pos,state.setValue(MOISTURE,MAX_MOISTURE),2);
            } else if (state.getValue(MOISTURE) > 0) level.setBlock(pos,state.setValue(MOISTURE,0),2);
            else if (!(level.getBlockState(pos.above()).getBlock() instanceof BushBlock) && !level.getBlockState(pos.above()).is(BlockTags.MAINTAINS_FARMLAND)) revert(null,state,level,pos);
        }
        @Override public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
            if (!(entity instanceof PlanetAnimals.InfectedChicken) && !BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath().equals("shlime") && !level.isClientSide && CommonHooks.onFarmlandTrample(level,pos,dirt(),distance,entity)) revert(entity,state,level,pos);
            entity.causeFallDamage(distance,1F,level.damageSources().fall());
        }
    }
}
