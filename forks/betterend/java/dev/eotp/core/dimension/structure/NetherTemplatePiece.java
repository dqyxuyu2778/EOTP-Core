package dev.eotp.core.dimension.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

final class NetherTemplatePiece extends TemplateStructurePiece {
    private final boolean keepAir;
    NetherTemplatePiece(StructureTemplateManager manager,ResourceLocation id,BlockPos pos,Rotation rotation,Mirror mirror,BlockPos pivot,boolean keepAir) {
        super(BridgeRegistration.TEMPLATE_PIECE.get(),0,manager,id,id.toString(),settings(rotation,mirror,pivot,keepAir),pos);
        this.keepAir=keepAir;
    }
    NetherTemplatePiece(StructurePieceSerializationContext ctx,CompoundTag nbt) {
        super(BridgeRegistration.TEMPLATE_PIECE.get(),nbt,ctx.structureTemplateManager(),id->settings(Rotation.valueOf(nbt.getString("Rotation")),Mirror.valueOf(nbt.getString("Mirror")),BlockPos.of(nbt.getLong("Pivot")),nbt.getBoolean("KeepAir")));
        this.keepAir=nbt.getBoolean("KeepAir");
    }
    private static StructurePlaceSettings settings(Rotation r,Mirror m,BlockPos pivot,boolean air) {
        return new StructurePlaceSettings().setRotation(r).setMirror(m).setRotationPivot(pivot).addProcessor(air?BlockIgnoreProcessor.STRUCTURE_BLOCK:BlockIgnoreProcessor.STRUCTURE_AND_AIR);
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag nbt) {
        super.addAdditionalSaveData(ctx,nbt);
        nbt.putString("Rotation",placeSettings.getRotation().name());
        nbt.putString("Mirror",placeSettings.getMirror().name());
        nbt.putLong("Pivot",placeSettings.getRotationPivot().asLong());
        nbt.putBoolean("KeepAir",keepAir);
    }
    @Override protected void handleDataMarker(String marker,BlockPos pos,ServerLevelAccessor world,RandomSource random,BoundingBox box) {}
}
