package dev.eotp.moreplanets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.registries.*;
import dev.eotp.moreplanets.dungeon.NibiruMobs;
/** Original world liquids on native NeoForge fluid/bucket transport and water interaction. */
public final class PlanetFluids {
 private static final DeferredRegister<FluidType> TYPES=DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES,"moreplanets");
 private static final DeferredRegister<Fluid> FLUIDS=DeferredRegister.create(Registries.FLUID,"moreplanets");
 public static final Map<String,Liquid> ALL=new LinkedHashMap<>();
 public static final class Liquid {
  public final String name;public final boolean lava;public final int color;
  public final DeferredHolder<FluidType,FluidType> type;
  public final DeferredHolder<Fluid,BaseFlowingFluid.Source> source;
  public final DeferredHolder<Fluid,BaseFlowingFluid.Flowing> flowing;
  public final DeferredBlock<LiquidBlock> block;public final DeferredItem<BucketItem> bucket;
  Liquid(String name,boolean lava,int color){
   this.name=name;this.lava=lava;this.color=color;
   boolean xp=name.equals("xpjuice");
   type=TYPES.register(name,()->new FluidType(FluidType.Properties.create().density(xp?800:lava?3000:1000).viscosity(xp?1500:lava?6000:1000).temperature(lava?1300:300).lightLevel(xp?10:lava?15:0).canSwim(!lava).canDrown(!lava).canExtinguish(!lava&&!xp).canHydrate(!lava&&!xp).canConvertToSource(!lava&&!xp)){});
   source=FLUIDS.register(name,()->new BaseFlowingFluid.Source(properties()){@Override protected void spreadTo(LevelAccessor level,BlockPos pos,BlockState state,Direction direction,FluidState fluid){if(!lava||!mixDown(level,pos,state,direction,MorePlanets.CONTENT.get("diona_rock").get().defaultBlockState()))super.spreadTo(level,pos,state,direction,fluid);}});flowing=FLUIDS.register("flowing_"+name,()->new BaseFlowingFluid.Flowing(properties()){@Override protected void spreadTo(LevelAccessor level,BlockPos pos,BlockState state,Direction direction,FluidState fluid){if(!lava||!mixDown(level,pos,state,direction,MorePlanets.CONTENT.get("diona_rock").get().defaultBlockState()))super.spreadTo(level,pos,state,direction,fluid);}});
   block=MorePlanets.BLOCKS.register(name,()->new WorldLiquid(this));bucket=MorePlanets.ITEMS.register(name+"_bucket",()->new BucketItem(source.get(),new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));
  }
  private BaseFlowingFluid.Properties properties(){return new BaseFlowingFluid.Properties(type,source,flowing).block(block).bucket(bucket).slopeFindDistance(lava?2:4).levelDecreasePerBlock(lava?2:1).tickRate(lava?30:5);}
 }
 static {add("infected_water_fluid_mp",false,0xff8a3924);add("purified_water_fluid",false,0xff6fbad8);add("cheese_milk_fluid",false,0xffffda83);add("infected_purlonite_water_fluid",false,0xff936fd5);add("infected_purlonite_lava_fluid",true,0xff6b3194);}
 private static void add(String name,boolean lava,int color){ALL.put(name,new Liquid(name,lava,color));}
 public static void register(IEventBus bus){
  // Match CompatibilityManagerMP: do not claim a second XP juice when a provider is loaded.
  var mods=net.neoforged.fml.ModList.get();
  if (!mods.isLoaded("openblocks") && !mods.isLoaded("enderio") && !mods.isLoaded("mob_grinding_utils") && !mods.isLoaded("mobgrindingutils"))
   add("xpjuice",false,0xffffffff);
  TYPES.register(bus);FLUIDS.register(bus);
 }
 public static boolean mixDown(LevelAccessor level,BlockPos pos,BlockState state,Direction direction,BlockState result){if(direction!=Direction.DOWN||!level.getFluidState(pos).is(FluidTags.WATER))return false;if(state.getBlock() instanceof LiquidBlock)level.setBlock(pos,net.neoforged.neoforge.event.EventHooks.fireFluidPlaceBlockEvent(level,pos,pos,result),3);level.levelEvent(1501,pos,0);return true;}
 public static BlockState state(String name){return ALL.get(name).block.get().defaultBlockState();}
 private static final class WorldLiquid extends LiquidBlock {
  private final Liquid liquid;
  WorldLiquid(Liquid liquid){super(liquid.source.get(),BlockBehaviour.Properties.ofFullCopy(liquid.lava?Blocks.LAVA:Blocks.WATER));this.liquid=liquid;}
  @Override protected void entityInside(BlockState state,Level level,BlockPos pos,Entity entity){
   super.entityInside(state,level,pos,entity);if(level.isClientSide)return;
   if(liquid.lava){entity.hurt(level.damageSources().lava(),4);entity.igniteForSeconds(15);return;}
   if(liquid.name.equals("infected_water_fluid_mp")){
    if(entity instanceof ItemEntity item&&item.getItem().is(Items.ARROW))item.setItem(new ItemStack(NibiruMobs.ARROW.get(),item.getItem().getCount()));
    if(entity instanceof LivingEntity living&&!(living instanceof Player player&&player.isCreative())){
     String id=BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();boolean nativeInfected=BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace().equals("moreplanets")&&(id.startsWith("infected_")||id.startsWith("vein_")||id.equals("giant_worm"));
     if(!nativeInfected)living.addEffect(new MobEffectInstance(ExpansionContent.SPORE,80));
    }
   }else if(liquid.name.equals("purified_water_fluid")&&entity instanceof LivingEntity living)living.addEffect(new MobEffectInstance(MobEffects.REGENERATION,80));
  }
  @Override protected void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){if(!mix(state,level,pos))super.onPlace(state,level,pos,old,moving);}
  @Override protected void neighborChanged(BlockState state,Level level,BlockPos pos,Block neighbor,BlockPos from,boolean moving){if(!mix(state,level,pos))super.neighborChanged(state,level,pos,neighbor,from,moving);}
  private boolean mix(BlockState state,Level level,BlockPos pos){
   if(!liquid.lava)return false;
   for(Direction direction:Direction.values())if(direction!=Direction.DOWN&&level.getFluidState(pos.relative(direction)).is(FluidTags.WATER)){
    boolean source=state.getValue(LEVEL)==0;level.setBlockAndUpdate(pos,source?Blocks.OBSIDIAN.defaultBlockState():MorePlanets.CONTENT.get("diona_cobblestone").get().defaultBlockState());level.levelEvent(1501,pos,0);
    if(source&&!level.isClientSide&&level.random.nextInt(500)==0)popResource(level,pos.above(),new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("moreplanets","infected_purlonite_shard"))));return true;
   }return false;
  }
 }
}
