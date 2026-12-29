package dev.eotp.core.dimension.structure;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
final class GhastHivePiece extends TemplateStructurePiece {
    GhastHivePiece(StructureTemplateManager manager,BlockPos pos,Rotation rotation) {
        super(BridgeRegistration.HIVE_PIECE.get(),0,manager,GhastHiveStructure.TEMPLATE,GhastHiveStructure.TEMPLATE.toString(),settings(manager,rotation),pos);
    }
    GhastHivePiece(StructurePieceSerializationContext ctx,CompoundTag tag) {
        super(BridgeRegistration.HIVE_PIECE.get(),tag,ctx.structureTemplateManager(),id->settings(ctx.structureTemplateManager(),Rotation.valueOf(tag.getString("Rotation"))));
    }
    private static StructurePlaceSettings settings(StructureTemplateManager manager,Rotation rotation) {
        var size=manager.getOrCreate(GhastHiveStructure.TEMPLATE).getSize();
        return new StructurePlaceSettings().setRotation(rotation).setRotationPivot(new BlockPos(size.getX()/2,0,size.getZ()/2))
            .addProcessor(BlockIgnoreProcessor.STRUCTURE_AND_AIR);
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) {
        super.addAdditionalSaveData(ctx,tag);tag.putString("Rotation",placeSettings.getRotation().name());
    }
    @Override protected void handleDataMarker(String name,BlockPos pos,ServerLevelAccessor level,RandomSource random,BoundingBox bounds) {}
}
