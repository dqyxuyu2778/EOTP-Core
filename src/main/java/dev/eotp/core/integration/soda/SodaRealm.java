package dev.eotp.core.integration.soda;

import com.mojang.serialization.MapCodec;
import dev.eotp.core.EOTPCore;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Physical behaviour only. The climate, primary materials and recipes are data in KubeJS. */
public final class SodaRealm {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, EOTPCore.id("soda_realm"));
    static final ResourceKey<Level> FRUIT = ResourceKey.create(Registries.DIMENSION, EOTPCore.id("fruit_realm"));
    static final ResourceKey<PoiType> GATE = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, EOTPCore.id("soda_portal"));
    static final TagKey<Block> GROUND = BlockTags.create(EOTPCore.id("soda/ground"));
    static final Supplier<SodaFrameBlock> FRAME = EOTPCore.BLOCKS.register("orange_soda_crystal_block",
            () -> new SodaFrameBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                    .mapColor(MapColor.COLOR_ORANGE).strength(2F, 6F).requiresCorrectToolForDrops().lightLevel(s -> 3)));
    static final Supplier<SodaPortalBlock> PORTAL = EOTPCore.BLOCKS.register("soda_portal",
            () -> new SodaPortalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                    .noCollission().noOcclusion().strength(-1F,3600000F).sound(SoundType.GLASS)
                    .lightLevel(s -> 12).noLootTable().pushReaction(PushReaction.BLOCK)));
    private static final Map<String, Supplier<? extends Block>> FLORA = new LinkedHashMap<>();

    enum Region {
        COLA("cola","cola_grass_block",MapColor.COLOR_RED),
        SPRITE("sprite","sprite_stone",MapColor.COLOR_CYAN),
        FANTA("fanta","fanta_sand",MapColor.COLOR_ORANGE),
        RAMUNE("ramune","ramune_gravel",MapColor.COLOR_LIGHT_BLUE),
        CREAM("cream","cream_sod",MapColor.SAND),
        JIANLI("jianlibao","jianli_strata",MapColor.TERRACOTTA_ORANGE),
        ARCTIC("arctic","arctic_blue_ice",MapColor.ICE),
        DEW("dew","dew_moss_rock",MapColor.COLOR_GREEN),
        KVASS("kvass","malt_soil",MapColor.COLOR_BROWN);
        final String id, ground;
        final MapColor tone;
        Region(String name, String primary, MapColor color) { id=name; ground=primary; tone=color; }
    }
    private SodaRealm() {}
    public static void register(IEventBus bus) {
        EOTPCore.ITEMS.registerSimpleBlockItem("orange_soda_crystal_block", FRAME);
        var poi = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, EOTPCore.MOD_ID);
        poi.register("soda_portal", () -> new PoiType(Set.copyOf(PORTAL.get().getStateDefinition().getPossibleStates()),0,1));
        poi.register(bus);
        DeferredRegister<Feature<?>> features = DeferredRegister.create(Registries.FEATURE, EOTPCore.MOD_ID);
        features.register("soda_landscape", SodaLandscapeFeature::new);
        features.register("soda_tree", SodaLandscapeFeature.PlantedTree::new);
        features.register(bus);
        for (Region r : Region.values()) {
            add(r, "log", () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).mapColor(r.tone)));
            add(r, "leaves", () -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(r.tone)));
            String tree = "soda_" + r.id;
            dev.eotp.core.integration.wood.RealmWoods.add(tree, r.tone, FLORA.get(tree + "_log"), FLORA.get(tree + "_leaves"));
            add(r, "grass", () -> new Herb(soft(r)));
            add(r, "bloom", () -> new Herb(soft(r)));
        }
        add(Region.DEW,"vine", () -> new Vine(soft(Region.DEW)));
    }
    private static BlockBehaviour.Properties soft(Region r) {
        return BlockBehaviour.Properties.of().mapColor(r.tone).noOcclusion().noCollission()
                .instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY);
    }
    private static <T extends Block> void add(Region r, String part, Supplier<T> create) {
        String name = "soda_"+r.id+"_"+part;
        var block = EOTPCore.BLOCKS.register(name, create);
        EOTPCore.ITEMS.registerSimpleBlockItem(block);
        FLORA.put(name,block);
    }
    static Block flora(Region r, String part) { return FLORA.get("soda_"+r.id+"_"+part).get(); }
    public static void display(CreativeModeTab.Output out) {
        out.accept(FRAME.get());
        FLORA.values().forEach(block -> out.accept(block.get()));
    }
    static final class Herb extends BushBlock {
        private static final MapCodec<Herb> CODEC = simpleCodec(Herb::new);
        private static final VoxelShape SHAPE = box(2,0,2,14,11,14);
        Herb(Properties properties) { super(properties); }
        @Override public MapCodec<Herb> codec() { return CODEC; }
        @Override protected boolean mayPlaceOn(BlockState below, BlockGetter level, BlockPos pos) {
            return below.is(GROUND) || super.mayPlaceOn(below,level,pos);
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {return SHAPE;}
    }
    static final class Vine extends Block {
        private static final MapCodec<Vine> CODEC = simpleCodec(Vine::new);
        private static final VoxelShape SHAPE = box(3,0,3,13,16,13);
        Vine(Properties properties) { super(properties); }
        @Override protected MapCodec<Vine> codec() { return CODEC; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {return SHAPE;}
        @Override protected boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
            BlockPos up = pos.above();
            var above = level.getBlockState(up);
            return above.is(this) || above.is(BlockTags.LEAVES) || above.isFaceSturdy(level, up, Direction.DOWN);
        }
        @Override protected BlockState updateShape(BlockState s, Direction face, BlockState other, LevelAccessor level, BlockPos p, BlockPos next) {
            return face==Direction.UP && !canSurvive(s,level,p) ? Blocks.AIR.defaultBlockState() : s;
        }
    }
}
