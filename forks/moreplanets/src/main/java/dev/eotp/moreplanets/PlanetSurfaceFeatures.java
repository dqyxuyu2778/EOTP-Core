package dev.eotp.moreplanets;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Native feature stages and biome temperature, retaining the planet's snow and ice instead of overworld blocks. */
public final class PlanetSurfaceFeatures {
 private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,"moreplanets");
 public static void register(IEventBus bus){FEATURES.register("nibiru_freeze_surface",FreezeSurface::new);FEATURES.register("green_vein_water",GreenVeinWater::new);FEATURES.register(bus);}
 /** Original green-vein biomes use purified water; run before vegetation and surface freezing. */
 private static final class GreenVeinWater extends Feature<NoneFeatureConfiguration>{
  GreenVeinWater(){super(NoneFeatureConfiguration.CODEC);}
  @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){
   WorldGenLevel level=context.level();BlockPos origin=context.origin();BlockPos.MutableBlockPos cursor=new BlockPos.MutableBlockPos();
   for(int x=0;x<16;x++)for(int z=0;z<16;z++){
    int bx=origin.getX()+x,bz=origin.getZ()+z,top=level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,bx,bz);
    for(int y=level.getMinBuildHeight();y<top;y++){
     cursor.set(bx,y,bz);
     if(level.getBlockState(cursor).is(PlanetFluids.ALL.get("infected_water_fluid_mp").block.get())&&level.getBiome(cursor).unwrapKey().map(k->k.location().getNamespace().equals("moreplanets")&&k.location().getPath().contains("green_vein")).orElse(false))
      level.setBlock(cursor,PlanetFluids.ALL.get("purified_water_fluid").block.get().defaultBlockState().setValue(LiquidBlock.LEVEL,level.getBlockState(cursor).getValue(LiquidBlock.LEVEL)),2);
    }
   }return true;
  }
 }
 private static final class FreezeSurface extends Feature<NoneFeatureConfiguration>{
  FreezeSurface(){super(NoneFeatureConfiguration.CODEC);}
  @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){
   WorldGenLevel level=context.level();BlockPos origin=context.origin();
   for(int x=0;x<16;x++)for(int z=0;z<16;z++){
    BlockPos top=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,origin.offset(x,0,z)),below=top.below();var biome=level.getBiome(top);
    if(biome.value().warmEnoughToRain(top))continue;
    if(level.getFluidState(below).is(PlanetFluids.ALL.get("infected_water_fluid_mp").source.get()))level.setBlock(below,PlanetNature.block("infected_ice").defaultBlockState(),2);
    String biomeId=biome.unwrapKey().map(k->k.location().getPath()).orElse("");BlockState snow=PlanetNature.block(biomeId.contains("green_vein")?"purified_snow_layer":"infected_snow_layer").defaultBlockState();
    if(level.isEmptyBlock(top)&&snow.canSurvive(level,top)){
     level.setBlock(top,snow,2);BlockState ground=level.getBlockState(below);if(ground.hasProperty(SnowyDirtBlock.SNOWY))level.setBlock(below,ground.setValue(SnowyDirtBlock.SNOWY,true),2);
    }
   }return true;
  }
 }
}
