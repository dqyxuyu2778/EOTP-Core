package dev.eotp.moreplanets;
import java.util.function.Function;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.carver.*;
import org.apache.commons.lang3.mutable.MutableBoolean;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Native cave/canyon geometry with the original planetary rock, protected liquids and lava floor. */
public final class PlanetCarvers {
 private static final DeferredRegister<WorldCarver<?>> TYPES=DeferredRegister.create(Registries.CARVER,"moreplanets");
 public static void register(IEventBus bus){for(String planet:java.util.List.of("diona","chalos","nibiru","fronos","koentus")){TYPES.register(planet+"_cave",()->new Cave(planet));if(!planet.equals("diona")&&!planet.equals("koentus"))TYPES.register(planet+"_canyon",()->new Canyon(planet));}TYPES.register(bus);}
 private static boolean carve(String planet,CarvingContext context,CarverConfiguration config,ChunkAccess chunk,Function<BlockPos,Holder<Biome>> biomes,BlockPos.MutableBlockPos pos){
  BlockState old=chunk.getBlockState(pos);if(!old.is(config.replaceable))return false;
  // Keep original surface water/milk intact instead of filling all sub-sea-level caves through disabled aquifers.
  for(Direction dir:Direction.values()){BlockPos nearby=pos.relative(dir);if(chunk.getPos().equals(new net.minecraft.world.level.ChunkPos(nearby))&&!chunk.getFluidState(nearby).isEmpty()&&!chunk.getFluidState(nearby).is(net.minecraft.tags.FluidTags.LAVA)&&!chunk.getBlockState(nearby).is(PlanetFluids.ALL.get("infected_purlonite_lava_fluid").block.get()))return false;}
  BlockState replacement=pos.getY()<10?(planet.equals("diona")?PlanetFluids.state("infected_purlonite_lava_fluid"):Blocks.LAVA.defaultBlockState()):Blocks.CAVE_AIR.defaultBlockState();chunk.setBlockState(pos,replacement,false);
  if(old.is(MorePlanets.CONTENT.get(planet.equals("diona")?"diona_surface_rock":planet.equals("koentus")?"koentus_regolith":planet.equals("chalos")?"cheese_grass_block":planet.equals("fronos")?"fronos_grass_block":"infected_grass_block").get())){
   BlockPos below=pos.below();Block dirt=MorePlanets.CONTENT.get(planet.equals("diona")?"diona_sub_surface_rock":planet.equals("koentus")?"koentus_fine_regolith":planet.equals("chalos")?"cheese_dirt":planet.equals("fronos")?"fronos_dirt":"infected_dirt").get();if(chunk.getBlockState(below).is(dirt))context.topMaterial(biomes,chunk,below,false).ifPresent(top->chunk.setBlockState(below,top,false));
  }
  return true;
 }
 private static final class Cave extends CaveWorldCarver {final String planet;Cave(String p){super(CaveCarverConfiguration.CODEC);planet=p;}@Override protected boolean carveBlock(CarvingContext context,CaveCarverConfiguration config,ChunkAccess chunk,Function<BlockPos,Holder<Biome>> biomes,CarvingMask mask,BlockPos.MutableBlockPos pos,BlockPos.MutableBlockPos check,Aquifer aquifer,MutableBoolean top){return PlanetCarvers.carve(planet,context,config,chunk,biomes,pos);}}
 private static final class Canyon extends CanyonWorldCarver {final String planet;Canyon(String p){super(CanyonCarverConfiguration.CODEC);planet=p;}@Override protected boolean carveBlock(CarvingContext context,CanyonCarverConfiguration config,ChunkAccess chunk,Function<BlockPos,Holder<Biome>> biomes,CarvingMask mask,BlockPos.MutableBlockPos pos,BlockPos.MutableBlockPos check,Aquifer aquifer,MutableBoolean top){return PlanetCarvers.carve(planet,context,config,chunk,biomes,pos);}}
}
