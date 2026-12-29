package dev.eotp.moreplanets;
import com.mojang.serialization.MapCodec;import net.minecraft.core.*;import net.minecraft.world.item.DyeColor;import net.minecraft.world.level.*;import net.minecraft.world.level.block.*;import net.minecraft.world.level.block.state.*;import net.minecraft.world.level.block.state.properties.BlockSetType;
/** Native panes, coloured beacon glass, pressure plates and original non-melting hardened ice. */
public final class PlanetDecorativeBlocks {
 public static void register(){
  MorePlanets.block("tinted_glass_pane",()->new StainedGlassPaneBlock(DyeColor.WHITE,BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_STAINED_GLASS_PANE).strength(.5F,20)));
  for(DyeColor color:DyeColor.values()){String id=color==DyeColor.LIGHT_GRAY?"silver":color.getName();
   MorePlanets.block(id+"_tinted_glass",()->new StainedGlassBlock(color,BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_STAINED_GLASS).mapColor(color).strength(.5F,20)));
   MorePlanets.block(id+"_tinted_glass_pane",()->new StainedGlassPaneBlock(color,BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_STAINED_GLASS_PANE).mapColor(color).strength(.5F,20)));
   MorePlanets.block(id+"_glowing_hardened_ice",()->new HardenedIce(color));
  }
  for(String name:new String[]{"oscalea","frolia"})MorePlanets.block(name+"_pressure_plate",()->new PressurePlateBlock(BlockSetType.OAK,BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PRESSURE_PLATE)));
  MorePlanets.block("koentus_ice",()->new IceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ICE).friction(1.05F)){
   @Override public Integer getBeaconColorMultiplier(BlockState state,LevelReader level,BlockPos pos,BlockPos beacon){return 0xff4e6591;}
  });
  MorePlanets.block("goldenite_crystals_block",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK).strength(5)));
  MorePlanets.block("anti_gravity_fragments_block",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(5)));
  MorePlanets.block("infected_purlonite_slime_block",()->new SlimeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SLIME_BLOCK).friction(.8F)){
   @Override public Integer getBeaconColorMultiplier(BlockState state,LevelReader level,BlockPos pos,BlockPos beacon){return 0xff443d54;}
   @Override public boolean isStickyBlock(BlockState state){return true;}
   @Override public boolean canStickTo(BlockState state,BlockState other){return !other.is(Blocks.HONEY_BLOCK);}
  });
 }
 private static final class HardenedIce extends HalfTransparentBlock {
  private final DyeColor color;HardenedIce(DyeColor color){super(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(.5F,.1F).friction(.98F).lightLevel(s->15).mapColor(color));this.color=color;}
  @Override protected int getLightBlock(BlockState state,BlockGetter level,BlockPos pos){return 3;}
  @Override public Integer getBeaconColorMultiplier(BlockState state,LevelReader level,BlockPos pos,BlockPos beacon){return 0xff000000|color.getTextureDiffuseColor();}
 }
}
