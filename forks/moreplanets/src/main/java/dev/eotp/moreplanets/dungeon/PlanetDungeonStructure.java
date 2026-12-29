package dev.eotp.moreplanets.dungeon;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.Codec;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.*;

public final class PlanetDungeonStructure extends Structure {
 public static final MapCodec<PlanetDungeonStructure> CODEC=RecordCodecBuilder.mapCodec(instance->instance.group(settingsCodec(instance),Codec.STRING.fieldOf("planet").forGetter(s->s.planet)).apply(instance,PlanetDungeonStructure::new));
 private final String planet;
 public PlanetDungeonStructure(StructureSettings settings,String planet) { super(settings); if(!Set.of("diona","chalos","nibiru").contains(planet))throw new IllegalArgumentException(planet);this.planet=planet; }
 @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
  int x=context.chunkPos().getMinBlockX()+2,z=context.chunkPos().getMinBlockZ()+2;
  return Optional.of(new GenerationStub(new BlockPos(x,31,z),builder->{
   var config=new DungeonConfigurationMP(planet); var random=context.random();
   LegacyDungeonPiece start=planet.equals("nibiru")?new DungeonStartNibiru(config,random,x,z):new DungeonStartMP(config,random,x,z);
   List<LegacyDungeonPiece> pieces=new ArrayList<>();start.buildComponent(start,pieces,random);
   // A failed original retry must not leave an incomplete dungeon without its treasure.
   if(!pieces.isEmpty() && (pieces.getLast() instanceof RoomTreasureMP || pieces.getLast() instanceof RoomTreasureNibiru))pieces.forEach(builder::addPiece);
  }));
 }
 @Override public StructureType<?> type() { return DungeonContent.STRUCTURE.get(); }
}
