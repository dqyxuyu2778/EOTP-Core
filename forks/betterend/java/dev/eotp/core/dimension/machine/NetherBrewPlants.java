package dev.eotp.core.dimension.machine;
import dev.eotp.core.dimension.ForkContent;
import dev.eotp.core.dimension.eden.blocks.CeilPlantBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;
public final class NetherBrewPlants {
    static final DeferredBlock<BlockBarrelCactus> CACTUS=ForkContent.BLOCKS.register("betternether/barrel_cactus",BlockBarrelCactus::new);
    static final DeferredBlock<CeilPlantBlock> HOOK=ForkContent.BLOCKS.register("betternether/hook_mushroom",
        () -> new CeilPlantBlock(Properties.ofFullCopy(Blocks.WARPED_ROOTS).lightLevel(state->13).sound(SoundType.CROP)) {
            @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
                return level.getBlockState(pos.above()).is(net.minecraft.tags.BlockTags.BASE_STONE_NETHER) || level.getBlockState(pos.above()).is(net.minecraft.tags.BlockTags.NYLIUM);
            }
        });
    static void register(net.neoforged.bus.api.IEventBus bus) {
        ForkContent.ITEMS.registerSimpleBlockItem(CACTUS);
        ForkContent.ITEMS.registerSimpleBlockItem(HOOK);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if(event.getTabKey()==net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS) {event.accept(CACTUS.get());event.accept(HOOK.get());}
        });
    }
}
