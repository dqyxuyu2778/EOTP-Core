package dev.eotp.core.integration.fruit;

import dev.eotp.core.EOTPCore;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registries only. KubeJS supplies the vanilla terrain, climate and decorated fruit biomes. */
public final class FruitRealm {
    static final ResourceKey<Level> FRUIT = ResourceKey.create(Registries.DIMENSION, EOTPCore.id("fruit_realm"));
    static final ResourceKey<Level> TWILIGHT = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.parse("twilightforest:twilight_forest"));
    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE,EOTPCore.MOD_ID);
    static final ResourceKey<PoiType> GATE = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE,EOTPCore.id("fruit_portal"));
    static final Supplier<Block> APPLES = EOTPCore.BLOCKS.register("apple_block", () -> new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(.7F).sound(SoundType.WART_BLOCK)));
    static final Supplier<FruitPortalBlock> PORTAL = EOTPCore.BLOCKS.register("fruit_portal", () -> new FruitPortalBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).noCollission().noOcclusion().strength(-1F,3600000F)
                    .sound(SoundType.GLASS).lightLevel(s -> 11).noLootTable().pushReaction(PushReaction.BLOCK)));
    private static final Supplier<Item> KEY = EOTPCore.ITEMS.register("aurora_apple", () -> new AuroraApple(new Item.Properties()));
    static final net.neoforged.neoforge.registries.DeferredBlock<Block> SOIL = EOTPCore.BLOCKS.register("fruit_dirt",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).mapColor(MapColor.COLOR_PINK)));
    private static final net.neoforged.neoforge.registries.DeferredBlock<Block> ROCK = EOTPCore.BLOCKS.register("fruit_stone",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_MAGENTA)
                    .requiresCorrectToolForDrops()));
    private static final List<Supplier<? extends Block>> GROUND = new ArrayList<>();
    private static final java.util.Map<ResourceLocation,Supplier<? extends Block>> TURF = new java.util.HashMap<>();
    private FruitRealm() {}

    public static void register(IEventBus bus) {
        EOTPCore.ITEMS.registerSimpleBlockItem("apple_block",APPLES);
        EOTPCore.ITEMS.registerSimpleBlockItem(SOIL);
        EOTPCore.ITEMS.registerSimpleBlockItem(ROCK);
        ground("berry",MapColor.COLOR_BLUE);
        ground("citrus",MapColor.COLOR_ORANGE);
        ground("grape",MapColor.COLOR_PURPLE);
        ground("apple",MapColor.COLOR_RED);
        ground("peach",MapColor.TERRACOTTA_ORANGE);
        ground("hawthorn",MapColor.TERRACOTTA_PINK);
        if (net.neoforged.fml.ModList.get().isLoaded("kaleidoscope_tavern")) OrchardGrapes.register();
        DeferredRegister<Feature<?>> features = DeferredRegister.create(Registries.FEATURE, EOTPCore.MOD_ID);
        features.register("fruit_river", FruitRiverFeature::new);
        FruitCultivars.register(features);
        FruitWilds.register(features);
        features.register(bus);
        POIS.register("fruit_portal", () -> new PoiType(Set.copyOf(PORTAL.get().getStateDefinition().getPossibleStates()),0,1));
        POIS.register(bus);
    }
    private static void ground(String name, MapColor tone) {
        var grass=EOTPCore.BLOCKS.register(name+"_grass_block", () -> new OrchardGrass(
                BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK).mapColor(tone)));
        EOTPCore.ITEMS.registerSimpleBlockItem(grass);
        GROUND.add(grass);
        TURF.put(EOTPCore.id("fruit/"+name),grass);
    }
    static Block turf(ServerLevel level,net.minecraft.core.BlockPos pos,Block fallback) {
        return level.getBiome(pos).unwrapKey().map(k->TURF.get(k.location())).map(s->(Block)s.get()).orElse(fallback);
    }
    public static void display(CreativeModeTab.Output out) {
        out.accept(APPLES.get()); out.accept(KEY.get()); out.accept(SOIL.get()); out.accept(ROCK.get());
        for (var ground : GROUND) out.accept(ground.get());
        FruitCultivars.display(out);
        FruitWilds.display(out);
    }

    private static final class AuroraApple extends Item {
        private AuroraApple(Properties properties) { super(properties); }

        // Called by NeoForge for this item alone. A tossed stack pays one apple per completed aperture.
        @Override public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
            if (!(entity.level() instanceof ServerLevel level) || !level.dimension().equals(TWILIGHT)
                    || entity.isOnPortalCooldown() || stack.isEmpty()) return false;
            if (entity.onGround() && entity.tickCount%10!=0) return false;
            if (!AppleFrame.ignite(level,entity.blockPosition())) return false;
            if (stack.getCount()==1) { entity.discard(); return true; }
            entity.setItem(stack.copyWithCount(stack.getCount()-1));
            entity.setPortalCooldown();
            return false;
        }
    }
}
