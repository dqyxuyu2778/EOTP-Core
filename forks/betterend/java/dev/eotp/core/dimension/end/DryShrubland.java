package dev.eotp.core.dimension.end;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import java.util.List;

public final class DryShrubland {
    public static final DeferredBlock<CrystalMountainBlocks.Moss> RUTISCUS = ForkContent.BLOCKS.register("betterend/rutiscus",
            () -> new CrystalMountainBlocks.Moss(MapColor.COLOR_ORANGE));
    public static final List<DeferredBlock<BushBlock>> PLANTS = List.of("orango", "aeridium", "lutebus", "lamellarium").stream()
            .map(DryShrubland::plant).toList();

    private static DeferredBlock<BushBlock> plant(String name) {
        return ForkContent.BLOCKS.register("betterend/" + name, () -> new ShrubPlant(BlockBehaviour.Properties.ofFullCopy(Blocks.FERN)));
    }

    static final class ShrubPlant extends BushBlock {
        private static final com.mojang.serialization.MapCodec<ShrubPlant> CODEC = simpleCodec(ShrubPlant::new);

        ShrubPlant(BlockBehaviour.Properties properties) { super(properties); }

        @Override protected com.mojang.serialization.MapCodec<ShrubPlant> codec() { return CODEC; }

        @Override protected boolean mayPlaceOn(BlockState ground, BlockGetter world, BlockPos pos) {
            return ground.is(RUTISCUS.get()) || EndMeadows.isIslandSoil(ground);
        }
    }

    public static void register(IEventBus bus) {
        ForkContent.ITEMS.registerSimpleBlockItem(RUTISCUS);
        PLANTS.forEach(ForkContent.ITEMS::registerSimpleBlockItem);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS) {
                event.accept(RUTISCUS.get());
                PLANTS.forEach(plant -> event.accept(plant.get()));
            }
        });
    }
}
