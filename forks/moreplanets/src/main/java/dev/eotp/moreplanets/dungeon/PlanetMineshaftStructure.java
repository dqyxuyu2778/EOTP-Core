package dev.eotp.moreplanets.dungeon;
import com.mojang.serialization.MapCodec;import com.mojang.serialization.Codec;import com.mojang.serialization.codecs.RecordCodecBuilder;import net.minecraft.core.BlockPos;import net.minecraft.world.level.levelgen.structure.*;import java.util.*;
public final class PlanetMineshaftStructure extends Structure {
 public static final MapCodec<PlanetMineshaftStructure> CODEC=RecordCodecBuilder.mapCodec(i->i.group(settingsCodec(i),Codec.BOOL.fieldOf("diona").forGetter(s->s.diona)).apply(i,PlanetMineshaftStructure::new));
 private final boolean diona;public PlanetMineshaftStructure(StructureSettings settings,boolean diona){super(settings);this.diona=diona;}
 @Override public StructureType<?> type(){return DungeonContent.MINESHAFT.get();}
 @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c){if(c.random().nextInt(80)>=Math.max(Math.abs(c.chunkPos().x),Math.abs(c.chunkPos().z)))return Optional.empty();return Optional.of(new GenerationStub(new BlockPos(c.chunkPos().getMinBlockX(),50,c.chunkPos().getMinBlockZ()),builder->{var pieces=new ArrayList<LegacyDungeonPiece>();LegacyDungeonPiece room=diona?new DionaMineshaftPieces.DionaRoom(0,c.random(),c.chunkPos().getMinBlockX()+2,c.chunkPos().getMinBlockZ()+2):new NibiruMineshaftPieces.NibiruRoom(0,c.random(),c.chunkPos().getMinBlockX()+2,c.chunkPos().getMinBlockZ()+2);pieces.add(room);room.buildComponent(room,pieces,c.random());pieces.forEach(builder::addPiece);builder.moveBelowSeaLevel(c.chunkGenerator().getSeaLevel(),c.chunkGenerator().getMinY(),c.random(),10);}));}
}
