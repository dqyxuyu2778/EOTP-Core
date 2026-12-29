package dev.eotp.core.integration.fruit;

import com.mojang.serialization.MapCodec;
import dev.eotp.core.EOTPCore;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Extra scenery for the six existing biomes. Crops, orchard leaves and saplings keep their own registrations. */
final class FruitWilds {
    static final List<String> REGIONS = List.of("berry", "apple", "peach", "hawthorn", "grape", "citrus");
    private static final List<MapColor> TONES = List.of(MapColor.COLOR_BLUE, MapColor.TERRACOTTA_ORANGE,
            MapColor.COLOR_PINK, MapColor.COLOR_RED, MapColor.COLOR_PURPLE, MapColor.COLOR_ORANGE);
    private static final Map<String, Supplier<? extends Block>> PARTS = new LinkedHashMap<>();
    static final ResourceLocation JUICE = ResourceLocation.fromNamespaceAndPath("kubejs", "mixed_fruit_juice");

    private FruitWilds() {}

    static void register(DeferredRegister<Feature<?>> features) {
        for (String region : REGIONS) {
            MapColor color = TONES.get(REGIONS.indexOf(region));
            for (String rock : List.of("outcrop", "vein", "marl")) rock(region, rock, color);
            for (String soil : List.of("rootsoil", "shore", "path"))
                add(region, soil, () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).mapColor(color)));
            add(region, "moss", () -> new OrchardGrass(BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK).mapColor(color)));
            add(region, "log", () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG)));
            add(region, "leaves", () -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(color)));
            dev.eotp.core.integration.wood.RealmWoods.add("fruit_wild_" + region, color,
                    PARTS.get(region + "_log"), PARTS.get(region + "_leaves"));
            add(region, "tassel", () -> new Tassel(foliage(color)));
            for (String flora : List.of("tuft", "bloom", "spire"))
                add(region, flora, () -> new Understory(foliage(color)));
            if (region.equals("berry") || region.equals("peach"))
                add(region, "pad", () -> new JuicePad(BlockBehaviour.Properties.ofFullCopy(Blocks.LILY_PAD).mapColor(color)));
        }
        rock("citrus", "zest", MapColor.COLOR_ORANGE);
        rock("citrus", "pith", MapColor.SAND);
        for (String kind : GiantAppleBlock.KINDS)
            add("apple", kind, () -> new GiantAppleBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.MELON)
                    .noOcclusion().sound(SoundType.WART_BLOCK).strength(.7F)));
        // Legacy apple pieces and lotus tiles have no separate items.
        PARTS.put("inlay", EOTPCore.BLOCKS.register("fruit_wild_inlay",
                () -> new Inlay(foliage(MapColor.PLANT).noLootTable())));
        features.register("orchard_grove", GroveFeature::new);
        features.register("orchard_landform", LandformFeature::new);
    }

    private static BlockBehaviour.Properties foliage(MapColor tone) {
        return BlockBehaviour.Properties.of().mapColor(tone).noOcclusion().noCollission()
                .instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY);
    }

    private static void rock(String region, String kind, MapColor color) {
        add(region, kind, () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE)
                .mapColor(color).requiresCorrectToolForDrops()));
    }

    private static <T extends Block> void add(String region, String part, Supplier<T> factory) {
        String name = region + "_" + part;
        var block = EOTPCore.BLOCKS.register("fruit_wild_" + name, factory);
        PARTS.put(name, block);
        EOTPCore.ITEMS.registerSimpleBlockItem(block);
    }

    static Block part(String region, String kind) {
        return PARTS.get(region + "_" + kind).get();
    }

    static Block inlay() { return PARTS.get("inlay").get(); }

    static void display(CreativeModeTab.Output out) {
        PARTS.forEach((name, block) -> { if (!name.equals("inlay")) out.accept(block.get()); });
    }

    static boolean juice(BlockState state) {
        var fluid = state.getFluidState();
        return fluid.isSource() && JUICE.equals(BuiltInRegistries.FLUID.getKey(fluid.getType()));
    }

    static final class Understory extends BushBlock {
        private static final MapCodec<Understory> CODEC = simpleCodec(Understory::new);
        private static final VoxelShape OUTLINE = Block.box(2, 0, 2, 14, 10, 14);
        Understory(Properties p) { super(p); }
        @Override public MapCodec<Understory> codec() { return CODEC; }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
            return OUTLINE;
        }
    }

    static final class JuicePad extends WaterlilyBlock {
        JuicePad(Properties p) { super(p); }
        @Override protected boolean mayPlaceOn(BlockState below, BlockGetter level, BlockPos pos) {
            return juice(below) || super.mayPlaceOn(below, level, pos);
        }
    }

    static final class Tassel extends Block {
        static final IntegerProperty FALL = IntegerProperty.create("fall", 0, 3);
        private static final VoxelShape OUTLINE = Block.box(2, 1, 2, 14, 16, 14);
        Tassel(Properties p) { super(p); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FALL); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) { return OUTLINE; }
        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            BlockPos up = pos.above();
            var base = level.getBlockState(up);
            return base.is(this) || base.is(BlockTags.LEAVES) || base.isFaceSturdy(level, up, Direction.DOWN);
        }
        @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
                                                   BlockPos here, BlockPos there) {
            return side == Direction.UP && !canSurvive(state, level, here) ? Blocks.AIR.defaultBlockState() : state;
        }
    }

    /** Quarter-block meshes baked as ordinary chunk geometry. No block entities, ticking or render hooks. */
    static final class Inlay extends Block {
        static final IntegerProperty TILE = IntegerProperty.create("tile", 0, 155);
        Inlay(Properties p) { super(p); }
        @Override protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos,
                                      net.minecraft.util.RandomSource random) {
            if (state.getValue(TILE) == 33) GiantAppleBlock.foldLegacy(level, pos);
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(TILE); }
    }
}
