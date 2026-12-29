package dev.eotp.core.dimension;

import com.mojang.serialization.MapCodec;
import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;

/** BetterEnd EndstoneDustBlock with vanilla registration and loot data. */
final class PortEndDust extends FallingBlock {
    static final DeferredBlock<PortEndDust> BLOCK = ForkContent.BLOCKS.register("betterend/endstone_dust", PortEndDust::new);
    static void register(net.neoforged.bus.api.IEventBus bus) {
        ForkContent.ITEMS.registerSimpleBlockItem(BLOCK);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS) event.accept(BLOCK.get());
        });
    }
    private static final MapCodec<PortEndDust> CODEC = MapCodec.unit(PortEndDust::new);
    private PortEndDust() { super(Properties.ofFullCopy(Blocks.SAND).mapColor(Blocks.END_STONE.defaultMapColor())); }
    @Override protected MapCodec<PortEndDust> codec() { return CODEC; }
    @Override public int getDustColor(BlockState state, BlockGetter level, BlockPos pos) { return 0xffe2efa8; }
}