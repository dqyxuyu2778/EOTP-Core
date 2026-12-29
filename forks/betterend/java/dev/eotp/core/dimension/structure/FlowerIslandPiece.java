package dev.eotp.core.dimension.structure;

import dev.eotp.core.dimension.eden.EndIslandShape;
import dev.eotp.core.dimension.end.EndMeadows;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

final class FlowerIslandPiece extends BasePiece {
    private BlockPos center;
    private EndIslandShape.IslandGeometry geometry;
    private int seed;

    FlowerIslandPiece(BlockPos center, EndIslandShape.IslandGeometry geometry, int seed) {
        super(BridgeRegistration.ISLAND_PIECE.get(), 0, BoundingBox.fromCorners(center.offset(-20,-12,-20), center.offset(20,6,20)));
        this.center = center;
        this.geometry = geometry;
        this.seed = seed;
    }
    FlowerIslandPiece(StructurePieceSerializationContext context, CompoundTag data) { super(BridgeRegistration.ISLAND_PIECE.get(), data); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putLong("Center", center.asLong());
        tag.putFloat("Radius", geometry.radius()); tag.putFloat("ScaleX", geometry.scaleX()); tag.putFloat("ScaleZ", geometry.scaleZ());
        tag.putInt("Noise", geometry.noiseSeed()); tag.putInt("Seed", seed);
    }
    @Override protected void fromNbt(CompoundTag tag) {
        center = BlockPos.of(tag.getLong("Center"));
        float r = tag.getFloat("Radius");
        geometry = new EndIslandShape.IslandGeometry(r,tag.getFloat("ScaleX"),2*r,tag.getFloat("ScaleZ"),0.8F/r,tag.getInt("Noise"));
        seed = tag.getInt("Seed");
    }
    @Override public void postProcess(WorldGenLevel world, StructureManager manager, ChunkGenerator generator, RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos anchor) {
        var field = EndIslandShape.shape(geometry);
        var cursor = new BlockPos.MutableBlockPos();
        var underlay = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/basic/umbralith"));
        for (int x = Math.max(clip.minX(), boundingBox.minX()); x <= Math.min(clip.maxX(), boundingBox.maxX()); x++) {
            for (int z = Math.max(clip.minZ(), boundingBox.minZ()); z <= Math.min(clip.maxZ(), boundingBox.maxZ()); z++) {
                var column = RandomSource.create(net.minecraft.util.Mth.getSeed(x,seed,z));
                int top = Integer.MIN_VALUE;
                int coat = 0;
                for (int y = boundingBox.maxY(); y >= boundingBox.minY(); y--) {
                    if (!field.test(cursor.set(x-center.getX(), y-center.getY(), z-center.getZ()))) continue;
                    var block = Blocks.END_STONE;
                    if (top == Integer.MIN_VALUE) {
                        top = y;
                        float patch = column.nextFloat();
                        if (column.nextFloat() >= 0.55F) coat = patch < 0.5F ? 1 : patch < 0.8F ? 2 : patch < 0.93F ? 3 : 4;
                        block = EndMeadows.COATS.get(coat).get();
                    } else if (coat != 0 && y == top-1) block = underlay;
                    if (clip.isInside(cursor.set(x,y,z))) world.setBlock(cursor, block.defaultBlockState(), 2);
                }
            }
        }
    }
}
