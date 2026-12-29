package dev.eotp.moreplanets;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
/** Native building materials, retaining the pinned upstream physical definitions. */
public final class FoundationContent {
 private FoundationContent() {}
 public static void register() {
  MorePlanets.block("infected_purlonite_planks", () -> new WoodMaterial(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).strength(2F,5F)));
  MorePlanets.block("infected_purlonite_fence", () -> new FenceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE).strength(2F,5F)));
  MorePlanets.block("alien_ship_decoration_0", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(2.0F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("alien_ship_decoration_1", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(2.0F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("polished_tin_decoration_block", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("polished_aluminum_decoration_block", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("dungeon_glowstone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(0.3F,100.0F).lightLevel(state -> 15)));
  MorePlanets.block("diona_dungeon_brick", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(4.0F,40.0F).requiresCorrectToolForDrops()));
  MorePlanets.block("koentus_regolith", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.25F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("koentus_fine_regolith", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.25F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("koentus_rock", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("koentus_cobblestone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(2.0F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("koentus_dungeon_brick", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(4.0F,40.0F).requiresCorrectToolForDrops()));
  MorePlanets.block("chalos_dungeon_brick", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(4.0F,40.0F).requiresCorrectToolForDrops()));
  MorePlanets.block("cheese_coarse_dirt", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).strength(0.55F,6F)));
  MorePlanets.block("cheese_spore_planks", () -> new WoodMaterial(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).strength(2.0F,5.0F)));
  MorePlanets.block("infected_coarse_dirt", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).strength(0.55F,6F)));
  MorePlanets.block("nibiru_vein_cobblestone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(2.0F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_stone_bricks", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_vein_stone_bricks", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_cracked_stone_bricks", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_chiseled_stone_bricks", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("nibiru_dungeon_brick", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(4.0F,40.0F).requiresCorrectToolForDrops()));
  MorePlanets.block("mossy_nibiru_dungeon_brick", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(4.0F,40.0F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_sandstone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(0.8F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_chiseled_sandstone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(0.8F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_cut_sandstone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(0.8F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_spruce_planks", () -> new WoodMaterial(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).strength(2.0F,5.0F)));
  MorePlanets.block("alien_berry_oak_planks", () -> new WoodMaterial(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).strength(2.0F,5.0F)));
  MorePlanets.block("infected_prismarine", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,10.0F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_prismarine_bricks", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,10.0F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_dark_prismarine", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,10.0F).requiresCorrectToolForDrops()));
  MorePlanets.block("terrastone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,10.0F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_dirt", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).strength(0.55F,6F)));
  MorePlanets.block("fronos_coarse_dirt", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).strength(0.55F,6F)));
  MorePlanets.block("fronos_stone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_cobblestone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(2.0F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_stone_bricks", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_mossy_stone_bricks", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_cracked_stone_bricks", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_chiseled_stone_bricks", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_dungeon_brick", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(4.0F,40.0F).requiresCorrectToolForDrops()));
  MorePlanets.block("oscalea_planks", () -> new WoodMaterial(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).strength(2.0F,5.0F)));
  MorePlanets.block("frolia_planks", () -> new WoodMaterial(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).strength(2.0F,5.0F)));
 }
 private static final class WoodMaterial extends Block {
  WoodMaterial(BlockBehaviour.Properties properties){super(properties);}
  @Override public int getFlammability(net.minecraft.world.level.block.state.BlockState state,net.minecraft.world.level.BlockGetter level,net.minecraft.core.BlockPos pos,net.minecraft.core.Direction face){return 20;}
  @Override public int getFireSpreadSpeed(net.minecraft.world.level.block.state.BlockState state,net.minecraft.world.level.BlockGetter level,net.minecraft.core.BlockPos pos,net.minecraft.core.Direction face){return 5;}
 }
}
