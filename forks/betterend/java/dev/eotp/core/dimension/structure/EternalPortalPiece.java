package dev.eotp.core.dimension.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.neoforge.registries.RegisterEvent;

final class EternalPortalPiece
extends TemplateStructurePiece {
    private final int erosion;
    private final boolean cover;
    public EternalPortalPiece(StructureTemplateManager structureTemplateManager, ResourceLocation resourceLocation, BlockPos centerPos, Rotation rotation, Mirror mirror, BlockPos halfSize) {
        this(structureTemplateManager, resourceLocation, centerPos, rotation, mirror, halfSize, 0, false);
    }

    public EternalPortalPiece(StructureTemplateManager structureTemplateManager, ResourceLocation resourceLocation, BlockPos centerPos, Rotation rotation, Mirror mirror, BlockPos halfSize, int erosion, boolean cover) {
        super(BridgeRegistration.ETERNAL_PIECE.get(), 0, structureTemplateManager, resourceLocation, resourceLocation.toString(), EternalPortalPiece.makeSettings(rotation, mirror, halfSize), EternalPortalPiece.shiftPos(rotation, mirror, halfSize, centerPos));
        this.erosion = erosion;
        this.cover = cover;
    }

    public EternalPortalPiece(StructureTemplateManager structureTemplateManager, CompoundTag compoundTag) {
        super(BridgeRegistration.ETERNAL_PIECE.get(), compoundTag, structureTemplateManager, resourceLocation -> EternalPortalPiece.makeSettings(compoundTag));
        this.erosion = compoundTag.contains("E") ? compoundTag.getInt("E") : 0;
        this.cover = compoundTag.contains("C") ? compoundTag.getBoolean("C") : true;
    }

    private static BlockPos shiftPos(Rotation rotation, Mirror mirror, BlockPos halfSize, BlockPos pos) {
        halfSize = StructureTemplate.transform((BlockPos)halfSize, (Mirror)mirror, (Rotation)rotation, (BlockPos)halfSize);
        return pos.offset(-halfSize.getX(), 0, -halfSize.getZ());
    }

    private static StructurePlaceSettings makeSettings(CompoundTag compoundTag) {
        return EternalPortalPiece.makeSettings(Rotation.valueOf((String)compoundTag.getString("R")), Mirror.valueOf((String)compoundTag.getString("M")), new BlockPos(compoundTag.getInt("RX"), compoundTag.getInt("RY"), compoundTag.getInt("RZ")));
    }

    private static StructurePlaceSettings makeSettings(Rotation rotation, Mirror mirror, BlockPos halfSize) {
        return new StructurePlaceSettings().setRotation(rotation).setMirror(mirror).setRotationPivot(halfSize).addProcessor((StructureProcessor)BlockIgnoreProcessor.STRUCTURE_BLOCK);
    }

    protected void addAdditionalSaveData(StructurePieceSerializationContext structurePieceSerializationContext, CompoundTag tag) {
        super.addAdditionalSaveData(structurePieceSerializationContext, tag);
        tag.putString("R", this.placeSettings.getRotation().name());
        tag.putString("M", this.placeSettings.getMirror().name());
        tag.putInt("RX", this.placeSettings.getRotationPivot().getX());
        tag.putInt("RY", this.placeSettings.getRotationPivot().getY());
        tag.putInt("RZ", this.placeSettings.getRotationPivot().getZ());
        tag.putInt("E", this.erosion);
        tag.putBoolean("C", this.cover);
    }

    protected void handleDataMarker(String string, BlockPos blockPos, ServerLevelAccessor serverLevelAccessor, RandomSource randomSource, BoundingBox boundingBox) {
    }

    public void postProcess(WorldGenLevel world, StructureManager structureManager, ChunkGenerator chunkGenerator, RandomSource random, BoundingBox boundingBox, ChunkPos chunkPos, BlockPos blockPos) {
        BlockPos.MutableBlockPos mPos;
        BlockState coverState = null;
        if (cover) {
            int x=Math.max(boundingBox.minX(),this.boundingBox.minX());
            int z=Math.max(boundingBox.minZ(),this.boundingBox.minZ());
            for (int y=blockPos.getY()+4;y>=blockPos.getY()-8;y--) {
                BlockState surface=world.getBlockState(new BlockPos(x,y,z));
                if (EternalPortalErosion.terrain(surface)) { coverState=surface; break; }
            }
        }
        super.postProcess(world, structureManager, chunkGenerator, random, boundingBox, chunkPos, blockPos);
        BoundingBox bounds = BoundingBox.fromCorners((Vec3i)new Vec3i(boundingBox.minX(), this.boundingBox.minY(), boundingBox.minZ()), (Vec3i)new Vec3i(boundingBox.maxX(), this.boundingBox.maxY(), boundingBox.maxZ()));
        if (this.erosion > 0) {
            int x1 = Math.min((int)bounds.maxX(), (int)this.boundingBox.maxX());
            int x0 = Math.max((int)bounds.minX(), (int)this.boundingBox.minX());
            int z1 = Math.min((int)bounds.maxZ(), (int)this.boundingBox.maxZ());
            int z0 = Math.max((int)bounds.minZ(), (int)this.boundingBox.minZ());
            bounds = BoundingBox.fromCorners((Vec3i)new Vec3i(x0, bounds.minY(), z0), (Vec3i)new Vec3i(x1, bounds.maxY(), z1));
            EternalPortalErosion.erode((WorldGenLevel)world, (BoundingBox)bounds, (int)this.erosion, (RandomSource)random);
        }
        if (this.cover) {
            EternalPortalErosion.cover((WorldGenLevel)world, (BoundingBox)bounds, (RandomSource)random, (BlockState)coverState);
        }
    }
}
