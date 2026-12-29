package dev.eotp.core.dimension.machine;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.*;
import java.util.function.Supplier;

public final class EndPedestals {
    public static final DeferredBlock<EndPedestal> CENTER = ForkContent.BLOCKS.register("betterend/infusion_pedestal", () -> new EndPedestal(Blocks.OBSIDIAN, true));
    public static final DeferredBlock<EndPedestal> PURPUR = ForkContent.BLOCKS.register("betterend/purpur_pedestal", () -> new EndPedestal(Blocks.PURPUR_PILLAR, false));
    private static final java.util.List<DeferredBlock<EndPedestal>> RITUAL_BASES = java.util.List.of(
        base("smaragdant_crystal", Blocks.AMETHYST_BLOCK),
        base("andesite", Blocks.ANDESITE),
        base("diorite", Blocks.DIORITE),
        base("granite", Blocks.GRANITE),
        base("quartz", Blocks.QUARTZ_BLOCK),
        base("flavolite", Blocks.END_STONE),
        base("sandy_jadestone", Blocks.END_STONE),
        base("azure_jadestone", Blocks.END_STONE),
        base("virid_jadestone", Blocks.END_STONE),
        base("sulphuric_rock", Blocks.END_STONE),
        base("umbralith", Blocks.END_STONE),
        base("violecite", Blocks.END_STONE)
    );
    private static DeferredBlock<EndPedestal> base(String stone, net.minecraft.world.level.block.Block material) {
        return ForkContent.BLOCKS.register("betterend/" + stone + "_pedestal", () -> new EndPedestal(material, false));
    }

    private static net.minecraft.world.level.block.Block[] pedestalBlocks() {
        return java.util.stream.Stream.concat(java.util.stream.Stream.of(CENTER, PURPUR), RITUAL_BASES.stream())
                .map(DeferredBlock::get).toArray(net.minecraft.world.level.block.Block[]::new);
    }

    public static final Supplier<BlockEntityType<EndPedestalEntity>> ENTITY = ForkContent.ENTITIES.register("betterend/infusion_pedestal",
        () -> BlockEntityType.Builder.of(EndPedestalEntity::new, pedestalBlocks()).build(null));
    private static final ForkContent.RegistryGroup<RecipeType<?>> TYPES = ForkContent.create(Registries.RECIPE_TYPE);
    private static final ForkContent.RegistryGroup<RecipeSerializer<?>> SERIALIZERS = ForkContent.create(Registries.RECIPE_SERIALIZER);
    public static final Supplier<RecipeType<EndInfusionRecipe>> RECIPES = TYPES.register("betterend/infusion", () -> RecipeType.simple(ForkContent.id("betterend/infusion")));
    public static final Supplier<EndInfusionRecipe.Serializer> SERIALIZER = SERIALIZERS.register("betterend/infusion", EndInfusionRecipe.Serializer::new);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        SERIALIZERS.register(bus);
        RITUAL_BASES.forEach(block -> ForkContent.ITEMS.registerSimpleBlockItem(block));
        ForkContent.ITEMS.registerSimpleBlockItem(CENTER);
        ForkContent.ITEMS.registerSimpleBlockItem(PURPUR);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                event.accept(CENTER.get());
                event.accept(PURPUR.get());
                RITUAL_BASES.forEach(block -> event.accept(block.get()));
            }
        });
    }
}
