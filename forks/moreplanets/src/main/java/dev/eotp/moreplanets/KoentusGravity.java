package dev.eotp.moreplanets;
import com.mojang.serialization.MapCodec;import net.minecraft.core.*;import net.minecraft.core.registries.*;import net.minecraft.core.particles.*;import net.minecraft.nbt.*;import net.minecraft.network.syncher.*;import net.minecraft.resources.*;import net.minecraft.server.level.ServerLevel;import net.minecraft.util.RandomSource;import net.minecraft.world.entity.*;import net.minecraft.world.entity.item.ItemEntity;import net.minecraft.world.level.*;import net.minecraft.world.level.block.*;import net.minecraft.world.level.block.entity.*;import net.minecraft.world.level.block.state.*;import net.minecraft.world.level.levelgen.Heightmap;import net.minecraft.world.level.levelgen.feature.*;import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;import net.minecraft.world.level.levelgen.structure.templatesystem.*;import net.minecraft.world.phys.shapes.*;import net.neoforged.bus.api.IEventBus;import net.neoforged.neoforge.common.NeoForge;import net.neoforged.neoforge.event.tick.EntityTickEvent;import net.neoforged.neoforge.registries.*;
/** Original Koentus floating-block and creep rules, adapted to native entity/feature APIs. */
public final class KoentusGravity {
 private static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");
 private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"moreplanets");
 private static final DeferredRegister<ParticleType<?>> PARTICLES=DeferredRegister.create(Registries.PARTICLE_TYPE,"moreplanets");
 public static final java.util.function.Supplier<SimpleParticleType> HARVEST_PARTICLE=PARTICLES.register("gravity_harvester",()->new SimpleParticleType(false));
 private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,"moreplanets");
 public static final java.util.function.Supplier<EntityType<FloatingBlock>> FLOATING=ENTITIES.register("anti_gravity_falling_block",()->EntityType.Builder.<FloatingBlock>of(FloatingBlock::new,MobCategory.MISC).sized(.98F,.98F).clientTrackingRange(10).updateInterval(2).build("moreplanets:anti_gravity_falling_block"));
 private static final java.util.function.Supplier<BlockEntityType<Extractor>> EXTRACTOR=BLOCK_ENTITIES.register("gravity_creep_extractor",()->BlockEntityType.Builder.of(Extractor::new,block("gravity_creep_extractor")).build(null));
 static Block block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("moreplanets",id));}
 public static void register(IEventBus bus){
  MorePlanets.block("anti_gravity_ore",()->new FloatingOre());MorePlanets.block("creep_block",()->new Creep(0));MorePlanets.block("gravity_creep_block",()->new Creep(1));MorePlanets.block("gravity_creep_extractor",ExtractorBlock::new);MorePlanets.block("gravity_creep_vines",()->new Vines());
  PARTICLES.register(bus);ENTITIES.register(bus);BLOCK_ENTITIES.register(bus);FEATURES.register("gravity_harvester",Harvester::new);FEATURES.register(bus);NeoForge.EVENT_BUS.addListener(KoentusGravity::items);
 }
 private static boolean gravity(BlockState s){return s.is(block("gravity_creep_block"))||s.is(block("gravity_creep_extractor"));}
 private static boolean tethered(LevelReader l,BlockPos p,boolean floating){for(Direction d:Direction.values())if(d!=(floating?Direction.UP:Direction.DOWN)){BlockState s=l.getBlockState(p.relative(d));if(floating?s.is(block("creep_block")):gravity(s))return true;}return false;}
 private static void rise(ServerLevel l,BlockPos p,BlockState s){if(p.getY()<l.getMaxBuildHeight()-1&&FallingBlock.isFree(l.getBlockState(p.above()))){FloatingBlock entity=FLOATING.get().create(l);entity.setState(s);entity.setPos(p.getX()+.5,p.getY(),p.getZ()+.5);if(l.getBlockEntity(p) instanceof Extractor e)entity.lifeTime=e.lifeTime;l.removeBlock(p,false);l.addFreshEntity(entity);}}
 private static class FloatingOre extends DropExperienceBlock {
  FloatingOre(){super(net.minecraft.util.valueproviders.UniformInt.of(3,7),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3).requiresCorrectToolForDrops());}
  @Override protected void onPlace(BlockState s,Level l,BlockPos p,BlockState old,boolean moving){l.scheduleTick(p,this,2);}
  @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block b,BlockPos from,boolean moving){l.scheduleTick(p,this,2);}
  @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){rise(l,p,s);}
 }
 private static class Creep extends FallingBlock {
  private final int kind;Creep(int kind){super(BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY).strength(.6F).sound(SoundType.SLIME_BLOCK));this.kind=kind;}
  @Override protected MapCodec<? extends FallingBlock> codec(){return simpleCodec(p->new Creep(kind));}
  @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){if(!tethered(l,p,kind!=0)){if(kind!=0)rise(l,p,s);else if(l.getBlockState(p.below()).is(block("gravity_creep_vines")))net.minecraft.world.entity.item.FallingBlockEntity.fall(l,p,s);else super.tick(s,l,p,r);}}
 }
 private static final class ExtractorBlock extends Creep implements EntityBlock {
  ExtractorBlock(){super(1);}
  @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Extractor(p,s);}
  @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type){return !l.isClientSide&&type==EXTRACTOR.get()?(world,pos,state,be)->((Extractor)be).tick():null;}
  @Override public void animateTick(BlockState s,Level l,BlockPos p,RandomSource r){for(int sign:new int[]{-1,1})if(!l.getBlockState(p.relative(sign>0?Direction.UP:Direction.DOWN)).isFaceSturdy(l,p.relative(sign>0?Direction.UP:Direction.DOWN),sign>0?Direction.UP:Direction.DOWN))for(int i=0;i<8;i++)l.addParticle(HARVEST_PARTICLE.get(),p.getX()+r.nextDouble(),p.getY()+(sign>0?0:-1),p.getZ()+r.nextDouble(),0,sign,0);}
 }
 public static final class Extractor extends BlockEntity {int lifeTime;Extractor(BlockPos p,BlockState s){super(EXTRACTOR.get(),p,s);}void tick(){if(lifeTime>0&&level.random.nextFloat()>.85F){lifeTime--;setChanged();}}
  @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider access){super.loadAdditional(tag,access);lifeTime=tag.getInt("LifeTime");}
  @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider access){super.saveAdditional(tag,access);tag.putInt("LifeTime",lifeTime);}
 }
 private static final class Vines extends BushBlock {Vines(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.FERN).noCollission().instabreak().lightLevel(s->4));}
  @Override protected MapCodec<? extends BushBlock> codec(){return simpleCodec(p->new Vines());}
  @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){BlockState up=l.getBlockState(p.above());return up.is(block("creep_block"))||gravity(up);}
  @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Shapes.block();}
 }
 public static final class FloatingBlock extends Entity {
  private static final EntityDataAccessor<BlockState> STATE=SynchedEntityData.defineId(FloatingBlock.class,EntityDataSerializers.BLOCK_STATE);int lifeTime;
  FloatingBlock(EntityType<? extends FloatingBlock> type,Level level){super(type,level);}
  void setState(BlockState s){entityData.set(STATE,s);}public BlockState state(){return entityData.get(STATE);}
  @Override protected void defineSynchedData(SynchedEntityData.Builder b){b.define(STATE,Blocks.AIR.defaultBlockState());}
  @Override public void tick(){super.tick();if(state().isAir()){if(!level().isClientSide)discard();return;}if(!isNoGravity())setDeltaMovement(getDeltaMovement().add(0,.005,0));move(MoverType.SELF,getDeltaMovement());setDeltaMovement(getDeltaMovement().scale(.9800000190734863));if(!level().isClientSide){BlockPos p=blockPosition();if(tickCount>200||p.getY()>=level().getMaxBuildHeight()){spawnAtLocation(state().getBlock());level().levelEvent(2001,p,Block.getId(state()));discard();}else if(!FallingBlock.isFree(level().getBlockState(p.above()))||verticalCollision){if(level().getBlockState(p).canBeReplaced()){level().setBlockAndUpdate(p,state());if(level().getBlockEntity(p) instanceof Extractor e){e.lifeTime=lifeTime;e.setChanged();}}else spawnAtLocation(state().getBlock());discard();}}else if(random.nextInt(8)==0)level().addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST,state()),getX()-.5+random.nextDouble(),getY()-.05,getZ()-.5+random.nextDouble(),0,0,0);}
  @Override protected void addAdditionalSaveData(CompoundTag tag){tag.put("BlockState",NbtUtils.writeBlockState(state()));tag.putInt("Age",tickCount);tag.putInt("LifeTime",lifeTime);}
  @Override protected void readAdditionalSaveData(CompoundTag tag){setState(NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK),tag.getCompound("BlockState")));tickCount=tag.getInt("Age");lifeTime=tag.getInt("LifeTime");}
 }
 private static void items(EntityTickEvent.Pre event){if(event.getEntity() instanceof ItemEntity item){var id=BuiltInRegistries.ITEM.getKey(item.getItem().getItem());if(id.getNamespace().equals("moreplanets")&&(id.getPath().equals("anti_gravity_fragments")||id.getPath().equals("anti_gravity_fragments_block")||id.getPath().startsWith("gravity_creep")))item.setNoGravity(true);}}
 private static final class Harvester extends Feature<NoneFeatureConfiguration>{Harvester(){super(NoneFeatureConfiguration.CODEC);}@Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){var level=c.level();var r=c.random();var template=level.getLevel().getStructureManager().getOrCreate(ResourceLocation.fromNamespaceAndPath("moreplanets","gravity_harvester/gravity_harvester_"+r.nextInt(3)));var rotation=Rotation.values()[r.nextInt(4)];var size=template.getSize(rotation);BlockPos p=c.origin().offset(r.nextInt(Math.max(1,16-size.getX())),2+r.nextInt(3),r.nextInt(Math.max(1,16-size.getZ())));p=StructureTemplate.getZeroPositionWithTransform(p,Mirror.NONE,rotation,template.getSize().getX(),template.getSize().getZ());var settings=new StructurePlaceSettings().setRotation(rotation).setIgnoreEntities(true).addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);template.placeInWorld(level,p,p,settings,r,2);for(var info:template.filterBlocks(p,settings,Blocks.STRUCTURE_BLOCK)){if(info.nbt()==null)continue;String marker=info.nbt().getString("metadata");if(marker.startsWith("extractor")){level.setBlock(info.pos(),block("gravity_creep_extractor").defaultBlockState(),2);if(level.getBlockEntity(info.pos()) instanceof Extractor e){e.lifeTime=6000+r.nextInt(6000);e.setChanged();}if(marker.equals("extractor_with_vines"))level.setBlock(info.pos().below(),block("gravity_creep_vines").defaultBlockState(),2);}}return true;}}
}
