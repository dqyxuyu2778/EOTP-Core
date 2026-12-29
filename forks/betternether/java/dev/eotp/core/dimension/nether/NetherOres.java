package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ForkContent;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class NetherOres {
    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.NETHERRACK).strength(3,5).requiresCorrectToolForDrops();
    }
    private static final DeferredBlock<DropExperienceBlock> RUBY = ForkContent.BLOCKS.register("betternether/nether_ruby_ore",
        () -> new DropExperienceBlock(ConstantInt.of(5),stone()));
    private static final DeferredBlock<DropExperienceBlock> LAPIS = ForkContent.BLOCKS.register("betternether/nether_lapis_ore",
        () -> new DropExperienceBlock(ConstantInt.of(3),stone()));
    private static final DeferredBlock<RedStoneOreBlock> REDSTONE = ForkContent.BLOCKS.register("betternether/nether_redstone_ore",
        () -> new RedStoneOreBlock(stone().randomTicks().lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 9 : 0)));
    public static void register(IEventBus bus) {
        ForkContent.ITEMS.registerSimpleBlockItem(RUBY,new Item.Properties().fireResistant());
        ForkContent.ITEMS.registerSimpleBlockItem(LAPIS); ForkContent.ITEMS.registerSimpleBlockItem(REDSTONE);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{
            if(e.getTabKey()==net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS) {
                e.accept(RUBY.get()); e.accept(LAPIS.get()); e.accept(REDSTONE.get());
            }
        });
    }
}
