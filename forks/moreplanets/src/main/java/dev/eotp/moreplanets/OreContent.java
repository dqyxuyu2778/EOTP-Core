package dev.eotp.moreplanets;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.Item;
public final class OreContent {
 private OreContent() {}
 public static void register(net.neoforged.bus.api.IEventBus bus) {
  OriginalCrystalBonus.register();
  OriginalOreBonus.TYPES.register(bus);
  MorePlanets.block("diona_tin_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("diona_copper_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("diona_aluminum_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("goldenite_crystals_ore", () -> new DropExperienceBlock(UniformInt.of(3,7),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("koentus_tin_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("koentus_copper_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("koentus_aluminum_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("koentus_iron_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("cheese_milk_ore", () -> new DropExperienceBlock(UniformInt.of(3,7),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(0.3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("chalos_iron_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("chalos_tin_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("chalos_copper_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("chalos_aluminum_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_iron_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_gold_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_tin_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_copper_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_aluminum_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_coal_ore", () -> new DropExperienceBlock(UniformInt.of(3,7),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_lapis_ore", () -> new DropExperienceBlock(UniformInt.of(2,5),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_diamond_ore", () -> new DropExperienceBlock(UniformInt.of(3,7),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_emerald_ore", () -> new DropExperienceBlock(UniformInt.of(3,7),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("infected_redstone_ore", () -> new RedStoneOreBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops().randomTicks().lightLevel(s -> s.getValue(RedStoneOreBlock.LIT)?9:0)));
  MorePlanets.block("infected_silicon_ore", () -> new DropExperienceBlock(UniformInt.of(3,7),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_iron_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_gold_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_tin_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_copper_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_aluminum_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_lead_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_coal_ore", () -> new DropExperienceBlock(UniformInt.of(0,2),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_lapis_ore", () -> new DropExperienceBlock(UniformInt.of(2,5),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_diamond_ore", () -> new DropExperienceBlock(UniformInt.of(3,7),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_emerald_ore", () -> new DropExperienceBlock(UniformInt.of(3,7),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_redstone_ore", () -> new RedStoneOreBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops().randomTicks().lightLevel(s -> s.getValue(RedStoneOreBlock.LIT)?9:0)));
  MorePlanets.block("fronos_silicon_ore", () -> new DropExperienceBlock(UniformInt.of(3,7),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("fronos_quartz_ore", () -> new DropExperienceBlock(UniformInt.of(2,5),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3F,6F).requiresCorrectToolForDrops()));
  MorePlanets.block("extrailonite_ore", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(5F,6F).requiresCorrectToolForDrops()));
 }
}
