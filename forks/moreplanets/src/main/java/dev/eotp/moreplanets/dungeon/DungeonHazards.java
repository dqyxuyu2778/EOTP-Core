package dev.eotp.moreplanets.dungeon;

import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.registries.*;
import dev.eotp.moreplanets.*;

public final class DungeonHazards {
 private static final DeferredRegister<FluidType> TYPES=DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES,"moreplanets");
 private static final DeferredRegister<Fluid> FLUIDS=DeferredRegister.create(Registries.FLUID,"moreplanets");
 public static final DeferredHolder<FluidType,FluidType> WASTE_TYPE=TYPES.register("nuclear_waste",()->new FluidType(FluidType.Properties.create().density(3000).viscosity(8000).temperature(2600).lightLevel(15).canExtinguish(false).canHydrate(false).canConvertToSource(false)){});
 public static final DeferredHolder<Fluid,BaseFlowingFluid.Source> WASTE=FLUIDS.register("nuclear_waste",()->new BaseFlowingFluid.Source(properties()){@Override protected void spreadTo(LevelAccessor level,BlockPos pos,BlockState state,Direction direction,FluidState fluid){if(!PlanetFluids.mixDown(level,pos,state,direction,Blocks.OBSIDIAN.defaultBlockState()))super.spreadTo(level,pos,state,direction,fluid);}});
 public static final DeferredHolder<Fluid,BaseFlowingFluid.Flowing> FLOWING_WASTE=FLUIDS.register("flowing_nuclear_waste",()->new BaseFlowingFluid.Flowing(properties()){@Override protected void spreadTo(LevelAccessor level,BlockPos pos,BlockState state,Direction direction,FluidState fluid){if(!PlanetFluids.mixDown(level,pos,state,direction,Blocks.OBSIDIAN.defaultBlockState()))super.spreadTo(level,pos,state,direction,fluid);}});
 public static final DeferredBlock<LiquidBlock> WASTE_BLOCK=MorePlanets.BLOCKS.register("nuclear_waste_fluid_block",()->new LiquidBlock(WASTE.get(),BlockBehaviour.Properties.ofFullCopy(Blocks.LAVA)) {
  private boolean mix(BlockState state,Level level,BlockPos pos){for(Direction d:Direction.values())if(d!=Direction.DOWN&&level.getFluidState(pos.relative(d)).is(net.minecraft.tags.FluidTags.WATER)){level.setBlockAndUpdate(pos,Blocks.OBSIDIAN.defaultBlockState());level.levelEvent(1501,pos,0);return true;}return false;}
  @Override protected void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){if(!mix(state,level,pos))super.onPlace(state,level,pos,old,moving);}
  @Override protected void neighborChanged(BlockState state,Level level,BlockPos pos,Block neighbor,BlockPos from,boolean moving){if(!mix(state,level,pos))super.neighborChanged(state,level,pos,neighbor,from,moving);}
  @Override protected void entityInside(BlockState state,Level level,BlockPos pos,Entity entity) { super.entityInside(state,level,pos,entity);entity.hurt(level.damageSources().lava(),4);entity.igniteForSeconds(15); }
 });
 public static final DeferredItem<BucketItem> BUCKET=MorePlanets.ITEMS.register("nuclear_waste_bucket",()->new BucketItem(WASTE.get(),new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET).fireResistant()));
 private static BaseFlowingFluid.Properties properties() { return new BaseFlowingFluid.Properties(WASTE_TYPE,WASTE,FLOWING_WASTE).block(WASTE_BLOCK).bucket(BUCKET).slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(30); }
 public static void register(IEventBus bus) { TYPES.register(bus);FLUIDS.register(bus); }
 public static final class InfectedWeb extends WebBlock { public InfectedWeb() { super(BlockBehaviour.Properties.ofFullCopy(Blocks.COBWEB).strength(4)); } }
 public static final class EggEntity extends net.minecraft.world.level.block.entity.BlockEntity {public EggEntity(BlockPos pos,BlockState state){super(DungeonContent.EGG_ENTITY.get(),pos,state);}}
 public static final class ZeliusEgg extends SlimeBlock implements net.minecraft.world.level.block.EntityBlock {
  @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new EggEntity(pos,state);}
  @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
  public ZeliusEgg() { super(BlockBehaviour.Properties.ofFullCopy(Blocks.SLIME_BLOCK).strength(.5F,0).friction(.8F).noOcclusion()); }
  @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) { return box(2,0,2,14,15,14); }
  @Override public void onBlockExploded(BlockState state,Level level,BlockPos pos,Explosion explosion) {
   if(!level.isClientSide) {
    Mob mob=level.random.nextInt(5)==0?ExpansionContent.CREEPER.get().create(level):ExpansionContent.ZOMBIE.get().create(level);
    if(mob!=null) { mob.moveTo(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,0,0);if(mob instanceof Creeper creeper) { var tag=new net.minecraft.nbt.CompoundTag();creeper.saveWithoutId(tag);tag.putBoolean("powered",true);creeper.load(tag); }level.addFreshEntity(mob); }
   }
   super.onBlockExploded(state,level,pos,explosion);
  }
 }
}
