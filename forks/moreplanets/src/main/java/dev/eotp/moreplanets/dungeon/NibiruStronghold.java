package dev.eotp.moreplanets.dungeon;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdStructure;

/** Native stronghold corridors/library/portal topology with More Planets' Nibiru palette. */
public final class NibiruStronghold extends StrongholdStructure {
 public static final MapCodec<NibiruStronghold> CODEC=simpleCodec(NibiruStronghold::new);
 public NibiruStronghold(StructureSettings settings){super(settings);}
 @Override public StructureType<?> type(){return DungeonContent.STRONGHOLD.get();}
 @Override public void afterPlace(WorldGenLevel level,StructureManager structures,ChunkGenerator generator,RandomSource random,BoundingBox bounds,ChunkPos chunk,PiecesContainer pieces){
  for(StructurePiece piece:pieces.pieces()) {
   BoundingBox b=piece.getBoundingBox();
   int minX=Math.max(b.minX(),bounds.minX()),maxX=Math.min(b.maxX(),bounds.maxX()),minZ=Math.max(b.minZ(),bounds.minZ()),maxZ=Math.min(b.maxZ(),bounds.maxZ());
   if(minX>maxX||minZ>maxZ)continue;
   for(BlockPos pos:BlockPos.betweenClosed(minX,Math.max(b.minY(),level.getMinBuildHeight()),minZ,maxX,Math.min(b.maxY(),level.getMaxBuildHeight()-1),maxZ)) {
    BlockState before=level.getBlockState(pos),after=remap(before);if(before!=after)level.setBlock(pos,after,2);
    if(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest&&chest.getLootTable()!=null) {
     String loot=chest.getLootTable().location().getPath();if(loot.startsWith("chests/stronghold_"))chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","chests/nibiru_"+loot.substring(7))),random.nextLong());
    }
    if(before.is(Blocks.SPAWNER)){level.setBlock(pos,DungeonContent.block("juicer_egg").defaultBlockState(),2);if(level.getBlockEntity(pos) instanceof JuicerEgg.Egg egg)egg.setNeedPlayerNearby();}
   }
  }
 }
 private static BlockState remap(BlockState state){
  String target=null;Block b=state.getBlock();
  if(b==Blocks.STONE_BRICKS)target="infected_stone_bricks";
  else if(b==Blocks.CRACKED_STONE_BRICKS)target="infected_cracked_stone_bricks";
  else if(b==Blocks.MOSSY_STONE_BRICKS)target="infected_vein_stone_bricks";
  else if(b==Blocks.INFESTED_STONE_BRICKS)target="infested_infected_stone_bricks";
  else if(b==Blocks.INFESTED_MOSSY_STONE_BRICKS)target="infested_infected_vein_stone_bricks";
  else if(b==Blocks.STONE_BRICK_STAIRS)target="infected_stone_bricks_stairs";
  else if(b==Blocks.STONE_BRICK_SLAB||b==Blocks.SMOOTH_STONE_SLAB)target="infected_stone_bricks_slab";
  else if(b==Blocks.COBBLESTONE)target="nibiru_cobblestone";
  else if(b==Blocks.COBBLESTONE_STAIRS)target="nibiru_cobblestone_stairs";
  else if(b==Blocks.OAK_PLANKS)target="infected_oak_planks";
  else if(b==Blocks.OAK_FENCE)target="infected_oak_fence";
  else if(b==Blocks.OAK_DOOR)target="infected_oak_door";
  else if(b==Blocks.BOOKSHELF)target="infected_oak_bookshelf";
  else if(b==Blocks.WALL_TORCH)target="infected_wall_torch";
  else if(b==Blocks.END_PORTAL_FRAME)target="vein_frame";
  else if(b==Blocks.END_PORTAL)target="vein_portal";
  else if(b==Blocks.LAVA)target="nuclear_waste_fluid_block";
  if(target==null)return state;
  BlockState mapped=DungeonContent.block(target).defaultBlockState();if(mapped.isAir())throw new IllegalStateException("Missing Nibiru structure block: "+target);
  for(Property<?> property:state.getProperties())mapped=copy(state,mapped,property);return mapped;
 }
 private static <T extends Comparable<T>> BlockState copy(BlockState from,BlockState to,Property<T> property){return to.hasProperty(property)?to.setValue(property,from.getValue(property)):to;}
}
