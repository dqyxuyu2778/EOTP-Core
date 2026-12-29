package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ForkContent;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.registries.*;
public final class HiveContent {
    public static final DeferredBlock<BlockPlantWall> MOSS=ForkContent.BLOCKS.register("betternether/wall_moss",()->new BlockPlantWall(MapColor.COLOR_RED));
    public static final DeferredBlock<BlockPlantWall> BROWN=ForkContent.BLOCKS.register("betternether/wall_mushroom_brown",()->new BlockPlantWall(MapColor.COLOR_BROWN,SoundType.CROP));
    public static final DeferredBlock<BlockPlantWall> RED=ForkContent.BLOCKS.register("betternether/wall_mushroom_red",()->new BlockPlantWall(MapColor.COLOR_RED,SoundType.CROP));
    public static final DeferredBlock<BlockWartSeed> SEED=ForkContent.BLOCKS.register("betternether/wart_seed",BlockWartSeed::new);
    public static final DeferredItem<ItemBlackApple> APPLE=ForkContent.ITEMS.register("betternether/black_apple",ItemBlackApple::new);
    public static void register(net.neoforged.bus.api.IEventBus bus) {
        ForkContent.ITEMS.registerSimpleBlockItem(MOSS); ForkContent.ITEMS.registerSimpleBlockItem(BROWN); ForkContent.ITEMS.registerSimpleBlockItem(RED); ForkContent.ITEMS.registerSimpleBlockItem(SEED);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event)->{
            if(event.getTabKey()==net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS){event.accept(MOSS.get());event.accept(BROWN.get());event.accept(RED.get());}
            if(event.getTabKey()==net.minecraft.world.item.CreativeModeTabs.FOOD_AND_DRINKS)event.accept(APPLE.get());
        });
    }
}
