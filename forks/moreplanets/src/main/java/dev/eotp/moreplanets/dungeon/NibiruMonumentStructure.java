package dev.eotp.moreplanets.dungeon;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
public final class NibiruMonumentStructure extends Structure {
 public static final MapCodec<NibiruMonumentStructure> CODEC=simpleCodec(NibiruMonumentStructure::new);
 public NibiruMonumentStructure(StructureSettings settings){super(settings);}
 @Override public StructureType<?> type(){return DungeonContent.MONUMENT.get();}
 @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext context){int x=context.chunkPos().getBlockX(8),z=context.chunkPos().getBlockZ(8);for(int radius:new int[]{16,29})for(var biome:context.biomeSource().getBiomesWithin(x,context.chunkGenerator().getSeaLevel(),z,radius,context.randomState().sampler())){if(radius==16?!biome.is(ResourceLocation.fromNamespaceAndPath("moreplanets","infected_deep_ocean")):!biome.is(TagKey.create(Registries.BIOME,ResourceLocation.fromNamespaceAndPath("moreplanets","nibiru_monument_surrounding"))))return Optional.empty();}return onTopOfChunkCenter(context,Heightmap.Types.OCEAN_FLOOR_WG,builder->builder.addPiece(new NibiruMonumentPieces.MonumentBuilding(context.random(),context.chunkPos().getMinBlockX()-29,context.chunkPos().getMinBlockZ()-29,Direction.Plane.HORIZONTAL.getRandomDirection(context.random()))));}
}
