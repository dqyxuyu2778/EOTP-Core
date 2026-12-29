package dev.eotp.moreplanets;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Native multi-noise climate routing, remapped exclusively to the original Nibiru biome families. */
public final class NibiruBiomeSource extends BiomeSource {
 public static final MapCodec<NibiruBiomeSource> CODEC=RecordCodecBuilder.mapCodec(i->i.group(MultiNoiseBiomeSourceParameterList.CODEC.fieldOf("preset").forGetter(s->s.preset),Codec.unboundedMap(Codec.STRING,Biome.CODEC.listOf()).fieldOf("families").forGetter(s->s.families),Biome.CODEC.fieldOf("fallback").forGetter(s->s.fallback)).apply(i,NibiruBiomeSource::new));
 private static final DeferredRegister<MapCodec<? extends BiomeSource>> SOURCES=DeferredRegister.create(Registries.BIOME_SOURCE,"moreplanets");
 private final Holder<MultiNoiseBiomeSourceParameterList> preset;
 private final Map<String,List<Holder<Biome>>> families;
 private final Holder<Biome> fallback;
 private final MultiNoiseBiomeSource nativeSource;
 public NibiruBiomeSource(Holder<MultiNoiseBiomeSourceParameterList> preset,Map<String,List<Holder<Biome>>> families,Holder<Biome> fallback){
  this.preset=preset;this.families=Map.copyOf(families);this.fallback=fallback;this.nativeSource=MultiNoiseBiomeSource.createFromPreset(preset);
  if(families.values().stream().anyMatch(List::isEmpty))throw new IllegalArgumentException("Nibiru biome family cannot be empty");
 }
 @Override protected MapCodec<? extends BiomeSource> codec(){return CODEC;}
 @Override protected Stream<Holder<Biome>> collectPossibleBiomes(){return Stream.concat(Stream.of(fallback),families.values().stream().flatMap(List::stream)).distinct();}
 @Override public Holder<Biome> getNoiseBiome(int x,int y,int z,Climate.Sampler sampler){
  var nativeBiome=nativeSource.getNoiseBiome(x,y,z,sampler);String name=nativeBiome.unwrapKey().map(k->k.location().getPath()).orElse("");var family=families.get(name);if(family==null)return fallback;
  // Modern climate values replace obsolete 1.12 GenLayer hill mutation; no new seed or terrain engine.
  float erosion=Climate.unquantizeCoord(sampler.sample(x,y,z).erosion());int index=Math.min(family.size()-1,Math.max(0,(int)((erosion+1)*.5F*family.size())));return family.get(index);
 }
 public static void register(IEventBus bus){SOURCES.register("nibiru",()->CODEC);SOURCES.register(bus);}
}
