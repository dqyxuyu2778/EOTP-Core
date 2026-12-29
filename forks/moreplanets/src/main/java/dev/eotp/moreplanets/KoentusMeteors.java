package dev.eotp.moreplanets;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;import net.minecraft.core.particles.*;import net.minecraft.core.registries.*;import net.minecraft.nbt.CompoundTag;import net.minecraft.network.syncher.*;import net.minecraft.server.level.*;import net.minecraft.util.RandomSource;import net.minecraft.world.entity.*;import net.minecraft.world.entity.item.FallingBlockEntity;import net.minecraft.world.entity.projectile.*;import net.minecraft.world.item.*;import net.minecraft.world.level.*;import net.minecraft.world.level.block.*;import net.minecraft.world.level.block.state.*;import net.minecraft.world.phys.*;import net.minecraft.world.phys.shapes.*;import net.neoforged.bus.api.IEventBus;import net.neoforged.neoforge.registries.*;import net.neoforged.neoforge.common.NeoForge;import net.neoforged.neoforge.event.tick.PlayerTickEvent;
/** Original Koentus meteor cadence, ballistic motion, impact and fragile fallen meteor. */
public final class KoentusMeteors {
 private static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");
 private static final DeferredRegister<ParticleType<?>> PARTICLES=DeferredRegister.create(Registries.PARTICLE_TYPE,"moreplanets");
 public static final DeferredHolder<ParticleType<?>,SimpleParticleType> SMOKE=PARTICLES.register("koentus_meteor_smoke",()->new SimpleParticleType(false));
 public static final DeferredHolder<EntityType<?>,EntityType<Meteor>> METEOR=ENTITIES.register("koentus_meteor",()->EntityType.Builder.<Meteor>of(Meteor::new,MobCategory.MISC).sized(1,1).fireImmune().clientTrackingRange(16).updateInterval(1).build("moreplanets:koentus_meteor"));
 public static void register(IEventBus bus){MorePlanets.block("fallen_koentus_meteor",Fallen::new);ENTITIES.register(bus);PARTICLES.register(bus);NeoForge.EVENT_BUS.addListener(KoentusMeteors::tick);}
 public static BlockState state(){return MorePlanets.CONTENT.get("fallen_koentus_meteor").get().defaultBlockState();}
 private static void tick(PlayerTickEvent.Post event){if(!(event.getEntity() instanceof ServerPlayer player)||!player.serverLevel().dimension().location().toString().equals("moreplanets:koentus"))return;var level=player.serverLevel();
  for(var other:level.players())if(other.getId()<player.getId()&&other.distanceToSqr(player)<10000)return;
  var random=level.random;int x=160+random.nextInt(20),z=random.nextInt(20)-10,px=player.blockPosition().getX(),distance=player.server.getPlayerList().getViewDistance();if(((x+px)>>4)-(px>>4)>=distance)x=(((px>>4)+distance)<<4)-1-px;
  double vx=random.nextDouble()*2-5,vz=random.nextDouble()*5-5;
  if(random.nextInt(1875)==0)spawn(level,player.getX()+x,player.getZ()+z,vx,vz,1+random.nextInt(2));if(random.nextInt(5625)==0)spawn(level,player.getX()+x,player.getZ()+z,vx,vz,3+random.nextInt(6));
 }
 private static void spawn(ServerLevel level,double x,double z,double vx,double vz,int size){var meteor=METEOR.get().create(level);if(meteor!=null&&level.hasChunkAt(BlockPos.containing(x,64,z))){meteor.moveTo(x,355,z,0,0);meteor.getEntityData().set(Meteor.SIZE,size);meteor.setDeltaMovement(vx,0,vz);level.addFreshEntity(meteor);}}
 public static final class Meteor extends Projectile {
  private static final EntityDataAccessor<Integer> SIZE=SynchedEntityData.defineId(Meteor.class,EntityDataSerializers.INT);
  public Meteor(EntityType<? extends Meteor> type,Level level){super(type,level);noPhysics=true;}
  public int size(){return entityData.get(SIZE);}
  @Override protected void defineSynchedData(SynchedEntityData.Builder builder){builder.define(SIZE,1);}
  @Override protected void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);tag.putInt("Size",size());}
  @Override protected void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);entityData.set(SIZE,Math.max(1,tag.getInt("Size")));}
  @Override public void tick(){super.tick();setYRot(getYRot()+2);setXRot(getXRot()+2);setDeltaMovement(getDeltaMovement().add(0,-.03999999910593033,0));HitResult hit=ProjectileUtil.getHitResultOnMoveVector(this,e->e.isPickable()&&!e.isSpectator(),ClipContext.Block.COLLIDER);move(MoverType.SELF,getDeltaMovement());if(hit.getType()!=HitResult.Type.MISS&&!net.neoforged.neoforge.event.EventHooks.onProjectileImpact(this,hit))onHit(hit);if(level().isClientSide)for(int i=0;i<5;i++)level().addParticle(ParticleTypes.LARGE_SMOKE,getX()+(random.nextDouble()-.5),getY()+1+random.nextDouble(),getZ()+(random.nextDouble()-.5),0,0,0);if(getY()<level().getMinBuildHeight()-20||getY()>=400)discard();}
  @Override protected void onHit(HitResult result){if(!level().isClientSide){var pos=result instanceof BlockHitResult block?block.getBlockPos():BlockPos.containing(result.getLocation());if(level().isEmptyBlock(pos.above()))level().setBlock(pos.above(),state(),3);level().levelEvent(2001,blockPosition(),Block.getId(state()));level().explode(this,getX(),getY(),getZ(),size()/3F+2,false,Level.ExplosionInteraction.MOB);}discard();}
 }
 public static final class Fallen extends FallingBlock {
  private static final MapCodec<Fallen> CODEC=simpleCodec(p->new Fallen());public Fallen(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(50,25).noOcclusion().requiresCorrectToolForDrops());}
  @Override protected MapCodec<? extends FallingBlock> codec(){return CODEC;}
  @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return Block.box(2.976,2,2.976,13.024,14,13.024);}
  @Override protected void falling(FallingBlockEntity entity){entity.dropItem=false;}
  @Override public void onLand(Level level,BlockPos pos,BlockState state,BlockState replaced,FallingBlockEntity entity){level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);level.levelEvent(2001,pos,Block.getId(state));if(level.random.nextInt(16)==0)popResource(level,pos,new ItemStack(Items.REDSTONE));var below=level.getBlockState(pos.below());if(below.is(net.minecraft.tags.BlockTags.IMPERMEABLE)||below.is(net.neoforged.neoforge.common.Tags.Blocks.GLASS_BLOCKS)){level.destroyBlock(pos.below(),false);int count=level.random.nextInt(3);if(count>0)popResource(level,pos,new ItemStack(Items.DIAMOND,count));}}
  @Override public void animateTick(BlockState state,Level level,BlockPos pos,RandomSource random){if(!level.getBlockState(pos.above()).isFaceSturdy(level,pos.above(),Direction.UP))for(int i=0;i<8;i++)level.addParticle(SMOKE.get(),pos.getX()+random.nextFloat(),pos.getY()-.5,pos.getZ()+random.nextFloat(),0,0,0);}
 }
}
