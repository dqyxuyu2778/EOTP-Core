package dev.eotp.core.dimension.nether;

import java.util.function.Supplier;
import dev.eotp.core.dimension.ForkContent;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class NetherTempleBlocks {
    static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(MapColor.COLOR_YELLOW).strength(3,10).requiresCorrectToolForDrops();
    }

    private static void add(String name,Supplier<Block> supplier) {
        var block=ForkContent.BLOCKS.register("betternether/"+name,supplier);
        ForkContent.ITEMS.registerSimpleBlockItem(block);
    }

    static final net.neoforged.neoforge.registries.DeferredBlock<BlockPottedPlant> POTTED=ForkContent.BLOCKS.register("betternether/potted_plant",BlockPottedPlant::new);
    public static void register() {
        add("cincinnasite_pillar",CincinnasitePillar::new);
        add("cincinnasite_pot",()->new BlockBNPot(Blocks.IRON_BLOCK));
        var bone=net.minecraft.world.level.block.state.properties.BlockSetType.CRIMSON;
        var metal=net.minecraft.world.level.block.state.properties.BlockSetType.GOLD;
        add("bone_button",()->new ButtonBlock(bone,30,BlockBehaviour.Properties.ofFullCopy(Blocks.CRIMSON_BUTTON)) {});
        add("bone_plate",()->new PressurePlateBlock(bone,BlockBehaviour.Properties.ofFullCopy(Blocks.CRIMSON_PRESSURE_PLATE)) {});
        add("cincinnasite_button",()->new ButtonBlock(metal,20,BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BUTTON)) {});
        add("cincinnasite_chain",()->new ChainBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHAIN)));
        add("cincinnasite_anvil",()->new AnvilBlock(metal().noOcclusion()) {});
        add("whispering_gourd_lantern",()->new CarvedPumpkinBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.JACK_O_LANTERN)) {});
        add("glowstone_stalactite",()->new BlockStalactite(Blocks.GLOWSTONE));
        add("gloomsculk_geode_crystal",()->new BlockGloomsculkCrystal(BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER).lightLevel(s->8).noOcclusion()));
        add("brick_pot",()->new BlockBNPot(Blocks.BRICKS));
        add("cincinnasite_pedestal",BlockCincinnasitePedestal::new);
        add("cincinnasite_lantern_small",BlockSmallLantern::new);
        add("pig_statue_respawner",BlockStatueRespawner::new);
        for(String suffix:new String[]{"","_soul"}) {
            add("cincinnasite_fire_bowl"+suffix,()->new BlockFireBowl(Blocks.IRON_BLOCK));
            add("bricks_fire_bowl"+suffix,()->new BlockFireBowl(Blocks.NETHER_BRICKS));
            add("netherite_fire_bowl"+suffix,()->new BlockFireBowl(Blocks.NETHERITE_BLOCK));
        }
    }
}
