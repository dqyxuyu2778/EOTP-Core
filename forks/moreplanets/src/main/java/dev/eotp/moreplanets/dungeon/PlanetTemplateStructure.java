package dev.eotp.moreplanets.dungeon;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
/** Original template assemblies; native generation-time terrain sampling and saved piece transforms. */
public final class PlanetTemplateStructure extends Structure {
 public static final MapCodec<PlanetTemplateStructure> CODEC=RecordCodecBuilder.mapCodec(instance->instance.group(settingsCodec(instance),Codec.STRING.fieldOf("kind").forGetter(s->s.kind)).apply(instance,PlanetTemplateStructure::new));
 private final String kind;
 public PlanetTemplateStructure(StructureSettings settings,String kind){super(settings);if(!Set.of("nibiru_igloo","cheese_spore_hut","rong_house","crashed_alien_ship","abandoned_satellite").contains(kind))throw new IllegalArgumentException(kind);this.kind=kind;}
 @Override public StructureType<?> type(){return DungeonContent.TEMPLATE_STRUCTURE.get();}
 @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext context){
  Rotation rotation=Rotation.getRandom(context.random());BlockPos origin=new BlockPos(context.chunkPos().getMinBlockX(),0,context.chunkPos().getMinBlockZ());
  int width=kind.equals("nibiru_igloo")?7:8,depth=8;long height=0;
  for(int x=0;x<width;x++)for(int z=0;z<depth;z++){BlockPos offset=new BlockPos(x,0,z).rotate(rotation).offset(origin);height+=Math.max(context.chunkGenerator().getSeaLevel(),context.chunkGenerator().getFirstOccupiedHeight(offset.getX(),offset.getZ(),Heightmap.Types.WORLD_SURFACE_WG,context.heightAccessor(),context.randomState())+1);}
  BlockPos base=origin.atY((int)(height/(width*depth))-(kind.equals("crashed_alien_ship")?4:kind.equals("rong_house")?2:1));var manager=context.structureTemplateManager();
  return Optional.of(new GenerationStub(base,builder->{
   if(kind.equals("crashed_alien_ship")){builder.addPiece(new PlanetTemplatePiece(manager,"crashed_alien_ship/bridge",base,rotation,false));builder.addPiece(new PlanetTemplatePiece(manager,"crashed_alien_ship/storage",base.offset(new BlockPos(11,0,-2).rotate(rotation)),rotation,false));builder.addPiece(new PlanetTemplatePiece(manager,"crashed_alien_ship/booster",base.offset(new BlockPos(27,0,-2).rotate(rotation)),rotation,false));}
   else if(kind.equals("abandoned_satellite")){builder.addPiece(new PlanetTemplatePiece(manager,"abandoned_satellite/satellite_base",base,rotation,false));builder.addPiece(new PlanetTemplatePiece(manager,"abandoned_satellite/dish_base",base.offset(new BlockPos(1,4,1).rotate(rotation)),rotation,false));builder.addPiece(new PlanetTemplatePiece(manager,"abandoned_satellite/dish",base.offset(new BlockPos(0,8,-4).rotate(rotation)),rotation,false));}
   else if(kind.equals("nibiru_igloo")){
    boolean basement=context.random().nextDouble()<.5;builder.addPiece(new PlanetTemplatePiece(manager,"nibiru_igloo/igloo_top",base,rotation,!basement));
    if(basement){int count=context.random().nextInt(8)+4;for(int j=0;j<count;j++)builder.addPiece(new PlanetTemplatePiece(manager,"nibiru_igloo/igloo_middle",base.offset(new BlockPos(2,-3-j*3,4).rotate(rotation)),rotation,false));builder.addPiece(new PlanetTemplatePiece(manager,"nibiru_igloo/igloo_bottom",base.offset(new BlockPos(0,-6-count*3,-2).rotate(rotation)),rotation,false));}
   }else if(kind.equals("rong_house")){builder.addPiece(new PlanetTemplatePiece(manager,"rong_house",base,rotation,false));}else{
    builder.addPiece(new PlanetTemplatePiece(manager,"cheese_spore_hut/cheese_spore_hut_stem",base,rotation,false));builder.addPiece(new PlanetTemplatePiece(manager,"cheese_spore_hut/cheese_spore_hut_top",base.offset(new BlockPos(-2,5,-2).rotate(rotation)),rotation,false));
   }
  }));
 }
}
