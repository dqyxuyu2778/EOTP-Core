package dev.eotp.moreplanets.dungeon;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import java.util.Optional;
public final class NibiruJungleStructure extends Structure {
 public static final MapCodec<NibiruJungleStructure> CODEC=simpleCodec(NibiruJungleStructure::new);
 public NibiruJungleStructure(StructureSettings settings){super(settings);}
 @Override public StructureType<?> type(){return DungeonContent.JUNGLE.get();}
 @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext context){return onTopOfChunkCenter(context,Heightmap.Types.WORLD_SURFACE_WG,builder->builder.addPiece(new NibiruJunglePieces.JungleTemple(context.random(),context.chunkPos().getMinBlockX(),context.chunkPos().getMinBlockZ())));}
}
