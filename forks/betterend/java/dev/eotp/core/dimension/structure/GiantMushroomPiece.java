package dev.eotp.core.dimension.structure;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Store one chunk of the upstream voxel shape per piece so loading a chunk never rebuilds the tree. */
final class GiantMushroomPiece extends StructurePiece {
    private final long[] positions;
    private final int[] indices;
    private final List<BlockState> palette;

    GiantMushroomPiece(Map<BlockPos,BlockState> voxels) {
        super(LakeRegistration.GIANT_MUSHROOM_PIECE.get(), 0, BoundingBox.encapsulatingPositions(voxels.keySet()).orElseThrow());
        var ids=new LinkedHashMap<BlockState,Integer>();
        positions = new long[voxels.size()];
        indices = new int[positions.length];
        int index=0;
        for (var entry : voxels.entrySet()) {
            positions[index]=entry.getKey().asLong();
            indices[index++]=ids.computeIfAbsent(entry.getValue(), ignored -> ids.size());
        }
        palette=List.copyOf(ids.keySet());
    }

    GiantMushroomPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(LakeRegistration.GIANT_MUSHROOM_PIECE.get(), tag);
        positions=tag.getLongArray("positions");
        indices=tag.getIntArray("states");
        var states=tag.getList("palette",Tag.TAG_COMPOUND);
        var blocks=context.registryAccess().lookupOrThrow(Registries.BLOCK);
        palette=new ArrayList<>(states.size());
        for (int i=0;i<states.size();i++) palette.add(NbtUtils.readBlockState(blocks,states.getCompound(i)));
        if (positions.length!=indices.length || Arrays.stream(indices).anyMatch(i->i<0 || i>=palette.size()))
            throw new IllegalArgumentException("Invalid giant glowshroom voxel palette");
    }

    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putLongArray("positions",positions);
        tag.putIntArray("states",indices);
        var states=new ListTag();
        for (var state : palette) states.add(NbtUtils.writeBlockState(state));
        tag.put("palette",states);
    }

    @Override public void postProcess(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox region,ChunkPos chunkPos,BlockPos origin) {
        var chunk=level.getChunk(chunkPos.x,chunkPos.z);
        for (int i=0;i<positions.length;i++) {
            var pos=BlockPos.of(positions[i]);
            if (region.isInside(pos) && !level.isOutsideBuildHeight(pos))
                chunk.setBlockState(pos,palette.get(indices[i]),false);
        }
        Heightmap.primeHeightmaps(chunk,EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG,Heightmap.Types.OCEAN_FLOOR_WG));
    }
}
