package dev.eotp.moreplanets.dungeon;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import java.util.Optional;
public final class NibiruPyramidStructure extends Structure {
 public static final MapCodec<NibiruPyramidStructure> CODEC=simpleCodec(NibiruPyramidStructure::new);
 public NibiruPyramidStructure(StructureSettings settings){super(settings);}
 @Override public StructureType<?> type(){return DungeonContent.PYRAMID.get();}
 @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext context){return onTopOfChunkCenter(context,Heightmap.Types.WORLD_SURFACE_WG,builder->builder.addPiece(new NibiruPyramidPieces.NibiruPyramid(context.random(),context.chunkPos().getMinBlockX(),context.chunkPos().getMinBlockZ())));}
}
