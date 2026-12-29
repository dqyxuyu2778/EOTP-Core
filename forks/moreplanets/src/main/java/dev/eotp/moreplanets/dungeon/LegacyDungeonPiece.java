package dev.eotp.moreplanets.dungeon;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** Narrow native bridge for the original room layout code, not a second world generator. */
public abstract class LegacyDungeonPiece extends StructurePiece {
 protected LegacyDungeonPiece() { super(DungeonContent.PIECE.get(),0,new BoundingBox(0,0,0,0,0,0)); }
 protected LegacyDungeonPiece(int depth){super(DungeonContent.PIECE.get(),depth,new BoundingBox(0,0,0,0,0,0));}
 public abstract boolean addComponentParts(WorldGenLevel level,RandomSource random,BoundingBox bounds);
 public void buildComponent(LegacyDungeonPiece parent,List<LegacyDungeonPiece> pieces,RandomSource random) {}
 protected abstract void writeStructureToNBT(CompoundTag tag);
 protected abstract void readStructureFromNBT(CompoundTag tag,StructureTemplateManager manager);
 @Override protected final void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag) {
  tag.putString("RoomKind",getClass().getSimpleName()); writeStructureToNBT(tag);
 }
 public static LegacyDungeonPiece load(StructurePieceSerializationContext context,CompoundTag tag) {
  try {
   var factory=DungeonContent.ROOM_TYPES.get(tag.getString("RoomKind"));
   if(factory==null) throw new IllegalArgumentException("Unknown More Planets room kind");
   LegacyDungeonPiece piece=factory.get(); int[] bb=tag.getIntArray("BB");
   if(bb.length!=6) throw new IllegalArgumentException("Malformed dungeon bounds");
   piece.boundingBox=new BoundingBox(bb[0],bb[1],bb[2],bb[3],bb[4],bb[5]);
   piece.setGenDepth(tag.getInt("GD"));
   piece.setOrientation(tag.getInt("O")==-1?null:net.minecraft.core.Direction.from2DDataValue(tag.getInt("O")));
   piece.readStructureFromNBT(tag,context.structureTemplateManager()); return piece;
  } catch(RuntimeException ex) { throw new IllegalArgumentException("Cannot restore More Planets dungeon piece",ex); }
 }
 @Override public final void postProcess(WorldGenLevel level,StructureManager structures,ChunkGenerator generator,RandomSource random,BoundingBox bounds,ChunkPos chunk,BlockPos pivot) { addComponentParts(level,random,bounds); }
 protected final void setBlockState(WorldGenLevel level,BlockState state,int x,int y,int z,BoundingBox bounds) { placeBlock(level,state,x,y,z,bounds); }
}
