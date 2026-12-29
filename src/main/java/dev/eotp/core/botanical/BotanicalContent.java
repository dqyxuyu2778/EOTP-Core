package dev.eotp.core.botanical;

import dev.eotp.core.EOTPCore;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import velrondevs.botania.common.block.SpecialFlowerBlock;
import velrondevs.botania.common.item.block.SpecialFlowerBlockItem;

public final class BotanicalContent {
    private BotanicalContent() {}
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, EOTPCore.MOD_ID);
    static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, EOTPCore.MOD_ID);

    static final Supplier<RecipeType<AlfheimTrade>> ALFHEIM_TYPE =
            TYPES.register("elven_trade", () -> new RecipeType<AlfheimTrade>() {});
    static final Supplier<RecipeSerializer<AlfheimTrade>> ALFHEIM_SERIALIZER =
            SERIALIZERS.register("elven_trade", AlfheimTrade.Serializer::new);
    static final Supplier<RecipeType<JellyRecipe>> JELLY_TYPE =
            TYPES.register("jelly_flower", () -> new RecipeType<JellyRecipe>() {});
    static final Supplier<RecipeSerializer<JellyRecipe>> JELLY_SERIALIZER = SERIALIZERS.register("jelly_flower", JellyRecipe.Serializer::new);
    static final Supplier<RecipeSerializer<PlatformRecipe>> PLATFORM_SERIALIZER =
            SERIALIZERS.register("terra_plate", PlatformRecipe.Serializer::new);
    static final DeferredBlock<SpecialFlowerBlock> FLOWER = EOTPCore.BLOCKS.register("jelly_flower", () ->
            new SpecialFlowerBlock(MobEffects.DIG_SPEED, 10, BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY),
                    () -> BotanicalContent.FLOWER_ENTITY.get()));
    static final DeferredItem<SpecialFlowerBlockItem> ITEM = EOTPCore.ITEMS.register("jelly_flower", () ->
            new SpecialFlowerBlockItem(FLOWER.get(), new Item.Properties()));
    static final Supplier<BlockEntityType<JellyFlowerEntity>> FLOWER_ENTITY = EOTPCore.ENTITIES.register("jelly_flower",
            () -> BlockEntityType.Builder.of(JellyFlowerEntity::new, FLOWER.get(), ManaDevices.JELLY.get()).build(null));

    private static final List<DeferredItem<Item>> JELLIES = List.of("rotten_flesh", "bone", "fiery_blood", "naga_scale",
                    "stormflash", "festive", "void_crystal", "fluix").stream()
            .map(name -> EOTPCore.ITEMS.registerSimpleItem(name + "_jelly", new Item.Properties())).toList();

    public static void register(IEventBus bus) {
        ManaDevices.register(bus);
        TYPES.register(bus);
        SERIALIZERS.register(bus);
    }

    public static void display(CreativeModeTab.Output output) {
        output.accept(ITEM.get());
        ManaDevices.display(output);
        JELLIES.forEach(item -> output.accept(item.get()));
    }
}

