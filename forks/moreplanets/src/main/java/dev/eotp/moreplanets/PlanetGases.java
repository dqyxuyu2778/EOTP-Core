package dev.eotp.moreplanets;
import net.minecraft.core.*;import net.minecraft.core.registries.*;import net.minecraft.world.item.*;import net.minecraft.world.level.*;import net.minecraft.world.level.block.*;import net.minecraft.world.level.block.state.*;import net.minecraft.world.level.block.state.properties.IntegerProperty;import net.minecraft.world.level.material.*;import net.neoforged.bus.api.IEventBus;import net.neoforged.neoforge.fluids.*;import net.neoforged.neoforge.registries.*;
public final class PlanetGases {
 static final IntegerProperty QUANTA=IntegerProperty.create("quanta",0,7);private static final DeferredRegister<FluidType> TYPES=DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES,"moreplanets");private static final DeferredRegister<Fluid> FLUIDS=DeferredRegister.create(Registries.FLUID,"moreplanets");
 public static final java.util.List<Gas> ALL=new java.util.ArrayList<>();
 public static final class Gas {public final String name;public final int density;public final DeferredHolder<FluidType,FluidType> type;public final DeferredHolder<Fluid,GasFluid> fluid;public final DeferredBlock<FiniteGasBlock> block;public final DeferredItem<BucketItem> bucket;
  Gas(String name,int density){this.name=name;this.density=density;type=TYPES.register(name,()->new FluidType(FluidType.Properties.create().density(density).viscosity(1000).canDrown(false).canSwim(false).canPushEntity(false).canExtinguish(false).canHydrate(false).canConvertToSource(false)){});fluid=FLUIDS.register(name,()->new GasFluid(this));block=MorePlanets.BLOCKS.register(name,()->new FiniteGasBlock(this));bucket=MorePlanets.ITEMS.register(name+"_bucket",()->new BucketItem(fluid.get(),new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));MorePlanets.ITEMS.registerSimpleBlockItem(block);ALL.add(this);}
 }
 static {new Gas("gaseous_cheese_milk",-1000);new Gas("helium_gas",-2000);}
 public static void register(IEventBus bus){TYPES.register(bus);FLUIDS.register(bus);}
 static Gas gas(String name){return ALL.stream().filter(g->g.name.equals(name)).findFirst().orElseThrow();}
 public static final class GasFluid extends BaseFlowingFluid.Source {
  private final Gas gas;GasFluid(Gas gas){super(new BaseFlowingFluid.Properties(gas.type,gas.fluid,gas.fluid).bucket(gas.bucket).tickRate(5));this.gas=gas;registerDefaultState(defaultFluidState().setValue(QUANTA,7));}
  @Override protected void createFluidStateDefinition(StateDefinition.Builder<Fluid,FluidState> b){super.createFluidStateDefinition(b);b.add(QUANTA);}
  @Override public int getAmount(FluidState s){return s.getValue(QUANTA)+1;}@Override public boolean isSource(FluidState s){return s.getValue(QUANTA)==7;}
  @Override public void tick(Level l,BlockPos p,FluidState s){} // The finite block retains the exact quanta; no infinite-source spreading.
  @Override protected BlockState createLegacyBlock(FluidState s){return gas.block.get().defaultBlockState().setValue(QUANTA,s.getValue(QUANTA));}
 }
}
