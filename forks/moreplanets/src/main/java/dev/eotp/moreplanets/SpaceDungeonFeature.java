package dev.eotp.moreplanets;
import dev.eotp.moreplanets.dungeon.DungeonContent;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Original WorldGenSpaceDungeons room and probabilities, using native loot/spawner APIs. */
public final class SpaceDungeonFeature extends Feature<NoneFeatureConfiguration> {
 private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,"moreplanets");
 public static void register(IEventBus bus){FEATURES.register("space_dungeon",SpaceDungeonFeature::new);FEATURES.register(bus);}
 public SpaceDungeonFeature(){super(NoneFeatureConfiguration.CODEC);}
 private static BlockState block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("moreplanets",id)).defaultBlockState();}
 @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){
  var level=context.level();var random=context.random();var origin=context.origin();String planet=level.getLevel().dimension().location().getPath();
  String chestId,wallId,mossId;
  switch(planet){
   case "diona" -> {chestId="diona_ancient_chest";wallId="diona_cobblestone";mossId="albetius_worm_egg_rock";}
   case "chalos" -> {chestId="chalos_ancient_chest";wallId="chalos_rock";mossId="cheese_slime_block";}
   case "nibiru" -> {chestId="nibiru_ancient_chest";wallId="nibiru_cobblestone";mossId="nibiru_vein_cobblestone";}
   case "koentus" -> {chestId="diona_ancient_chest";wallId="koentus_cobblestone";mossId="albetius_worm_egg_rock";}
   default -> {return false;}
  }
  BlockState chest=block(chestId),wall=block(wallId),moss=block(mossId);
  int rx=2+random.nextInt(2),rz=2+random.nextInt(2),openings=0;
  if(origin.getY()-1<level.getMinBuildHeight()||origin.getY()+4>=level.getMaxBuildHeight())return false;
  for(int x=-rx-1;x<=rx+1;x++)for(int y=-1;y<=4;y++)for(int z=-rz-1;z<=rz+1;z++){
   var pos=origin.offset(x,y,z);if((y==-1||y==4)&&!level.getBlockState(pos).isSolid())return false;
   if((Math.abs(x)==rx+1||Math.abs(z)==rz+1)&&y==0&&level.isEmptyBlock(pos)&&level.isEmptyBlock(pos.above()))openings++;
  }
  if(openings<1||openings>5)return false;
  for(int x=-rx-1;x<=rx+1;x++)for(int y=3;y>=-1;y--)for(int z=-rz-1;z<=rz+1;z++){
   var pos=origin.offset(x,y,z);var old=level.getBlockState(pos);
   if(Math.abs(x)!=rx+1&&Math.abs(z)!=rz+1&&y!=-1){if(!old.is(chest.getBlock()))level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);}
   else if(!level.getBlockState(pos.below()).isSolid())level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
   else if(old.isSolid()&&!old.is(chest.getBlock()))level.setBlock(pos,y==-1&&random.nextInt(4)!=0?moss:wall,2);
  }
  for(int i=0;i<2;i++)for(int attempt=0;attempt<3;attempt++){
   var pos=origin.offset(random.nextInt(rx*2+1)-rx,0,random.nextInt(rz*2+1)-rz);if(!level.isEmptyBlock(pos))continue;int solid=0;
   for(var dir:Direction.Plane.HORIZONTAL)if(level.getBlockState(pos.relative(dir)).isSolid())solid++;
   if(solid==1){level.setBlock(pos,StructurePiece.reorient(level,pos,chest),2);RandomizableContainer.setBlockEntityLootTable(level,random,pos,DungeonContent.COMMON_LOOT);break;}
  }
  level.setBlock(origin,Blocks.SPAWNER.defaultBlockState(),2);
  // Galacticraft evolved mobs are replaced by existing planetary equivalents; no GC dependency.
  String mob=random.nextInt(5)==0?"infected_purlonite_spider":random.nextInt(10)==0?"zelius_skeleton":random.nextInt(25)==0?"zelius_creeper":"zelius_zombie";
  if(planet.equals("nibiru"))mob=mob.equals("infected_purlonite_spider")?"infected_cave_spider":mob.replace("zelius_","infected_");
  EntityType<?> type=BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("moreplanets",mob));
  if(level.getBlockEntity(origin) instanceof SpawnerBlockEntity spawner)spawner.setEntityId(type,random);
  return true;
 }
}
