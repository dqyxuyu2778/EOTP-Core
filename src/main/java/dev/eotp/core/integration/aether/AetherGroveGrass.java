package dev.eotp.core.integration.aether;

import com.aetherteam.aether.block.AetherBlocks;
import com.aetherteam.aether.block.natural.AetherGrassBlock;
import dev.eotp.core.EOTPCore;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class AetherGroveGrass {
    private AetherGroveGrass() {}

    public static void register(IEventBus bus) {
        var logicGrass = registerGrass("logic_grass");
        var sourceGrass = registerGrass("source_grass");
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(CreativeModeTabs.NATURAL_BLOCKS)) {
                event.accept(logicGrass.get());
                event.accept(sourceGrass.get());
            }
        });
    }

    private static DeferredBlock<AetherGrassBlock> registerGrass(String name) {
        DeferredBlock<AetherGrassBlock> block = EOTPCore.BLOCKS.register(name, () -> {
            var nativeGrass = AetherBlocks.AETHER_GRASS_BLOCK.get();
            return new AetherGrassBlock(BlockBehaviour.Properties.ofFullCopy(nativeGrass));
        });
        EOTPCore.ITEMS.registerSimpleBlockItem(block);
        return block;
    }
}
