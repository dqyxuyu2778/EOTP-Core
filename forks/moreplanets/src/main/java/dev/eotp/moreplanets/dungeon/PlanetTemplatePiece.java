package dev.eotp.moreplanets.dungeon;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
public final class PlanetTemplatePiece extends TemplateStructurePiece {
 private final boolean closeEntrance;
 private final java.util.Set<Long> spawnedMarkers=new java.util.HashSet<>();
 private static StructurePlaceSettings settings(Rotation rotation,String name){var settings=new StructurePlaceSettings().setRotation(rotation).addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);if(name.contains("crashed_alien_ship"))settings.addProcessor(new RuinProcessor(.8F));else if(name.contains("abandoned_satellite"))settings.addProcessor(new RuinProcessor(.85F));return settings;}
 public PlanetTemplatePiece(StructureTemplateManager manager,String name,BlockPos pos,Rotation rotation,boolean close){super(DungeonContent.TEMPLATE_PIECE.get(),0,manager,ResourceLocation.fromNamespaceAndPath("moreplanets",name),"moreplanets:"+name,settings(rotation,name),pos);closeEntrance=close;}
 public PlanetTemplatePiece(StructurePieceSerializationContext context,CompoundTag tag){super(DungeonContent.TEMPLATE_PIECE.get(),tag,context.structureTemplateManager(),id->settings(Rotation.valueOf(tag.getString("Rotation")),id.toString()));closeEntrance=tag.getBoolean("CloseEntrance");for(long pos:tag.getLongArray("SpawnedMarkers"))spawnedMarkers.add(pos);}
 @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag){super.addAdditionalSaveData(context,tag);tag.putString("Rotation",getRotation().name());tag.putBoolean("CloseEntrance",closeEntrance);tag.putLongArray("SpawnedMarkers",spawnedMarkers.stream().mapToLong(Long::longValue).toArray());}
 @Override public void postProcess(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,RandomSource random,BoundingBox box,ChunkPos chunk,BlockPos pivot){super.postProcess(level,manager,generator,random,box,chunk,pivot);if(closeEntrance){BlockPos pos=templatePosition.offset(new BlockPos(3,0,5).rotate(getRotation()));if(box.isInside(pos))level.setBlock(pos,DungeonContent.block("infected_snow").defaultBlockState(),3);}}
 @Override protected void handleDataMarker(String marker,BlockPos pos,ServerLevelAccessor level,RandomSource random,BoundingBox box){
  if(!box.isInside(pos))return;
  if(marker.equals("ruin_alien_chest")||marker.equals("ruin_probe")||marker.equals("ruin_chest_and_wire")){level.setBlock(pos,marker.equals("ruin_probe") ? DungeonContent.block("alien_defender_beacon").defaultBlockState() : Blocks.AIR.defaultBlockState(),3);if(level.getBlockEntity(pos.below()) instanceof RandomizableContainerBlockEntity container){String loot=marker.equals("ruin_alien_chest")?"crashed_alien_ship":"crashed_alien_probe";container.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","chests/"+loot)),random.nextLong());container.setChanged();}return;}
  if(marker.equals("ruin_chest_or_crystals")){if(random.nextFloat()>.95F){level.setBlock(pos,DungeonContent.block("alien_chest").defaultBlockState().setValue(ChestBlock.FACING,getRotation().rotate(Direction.NORTH)),3);if(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest)chest.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","chests/crashed_alien_ship")),random.nextLong());}else if(random.nextFloat()>.75F){level.setBlock(pos,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("stellaris","meteorite")).defaultBlockState(),3);}else level.setBlock(pos,DungeonContent.block("infected_purlonite_crystal").defaultBlockState(),3);return;}
  if(marker.equals("fronos_foliage")){String[] choices={"nemophila","pink_blechnum","purple_bush","fronos_fern"};level.setBlock(pos,DungeonContent.block(choices[random.nextInt(choices.length)]).defaultBlockState(),3);return;}
  if(marker.equals("rong_with_white_carpet")){
   level.setBlock(pos,Blocks.WHITE_CARPET.defaultBlockState(),3);
   if(spawnedMarkers.add(pos.asLong())){var wolf=net.minecraft.world.entity.EntityType.WOLF.create(level.getLevel());CompoundTag wolfData=new CompoundTag();wolf.addAdditionalSaveData(wolfData);wolfData.putByte("CollarColor",(byte)net.minecraft.world.item.DyeColor.LIGHT_BLUE.getId());wolf.readAdditionalSaveData(wolfData);wolf.setTame(true,true);wolf.setHealth(20);wolf.setCustomName(net.minecraft.network.chat.Component.literal("Rong"));wolf.setOrderedToSit(true);wolf.setInSittingPose(true);wolf.setPersistenceRequired();wolf.setVariant(level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.WOLF_VARIANT).getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.WOLF_VARIANT,ResourceLocation.fromNamespaceAndPath("moreplanets","rong"))));wolf.moveTo(pos.getX()+.5,pos.getY()+.25,pos.getZ()+.5,0,0);level.addFreshEntity(wolf);}return;
  }
  if(marker.equals("rong_painting")){
   level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
   if(spawnedMarkers.add(pos.asLong())){var variant=level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.PAINTING_VARIANT).getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.PAINTING_VARIANT,ResourceLocation.fromNamespaceAndPath("moreplanets","rong")));var painting=new net.minecraft.world.entity.decoration.Painting(level.getLevel(),pos,getRotation().rotate(Direction.EAST),variant);level.addFreshEntity(painting);}return;
  }
  if(marker.equals("cheese_cake")){level.setBlock(pos,DungeonContent.block("cheese_milk_cake").defaultBlockState().setValue(CakeBlock.BITES,1+random.nextInt(4)),3);return;}
  level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
  BlockEntity below=level.getBlockEntity(pos.below());
  if((marker.equals("chest")||marker.equals("hut_chest")||marker.equals("hut_shulker"))&&below instanceof RandomizableContainerBlockEntity chest){chest.setLootTable(DungeonContent.COMMON_LOOT,random.nextLong());chest.setChanged();}
  else if(marker.equals("hut_brewing")&&below instanceof BrewingStandBlockEntity stand){CompoundTag tag=stand.saveWithoutMetadata(level.registryAccess());tag.putByte("Fuel",(byte)random.nextInt(20));stand.loadWithComponents(tag,level.registryAccess());stand.setChanged();}
 }
}
