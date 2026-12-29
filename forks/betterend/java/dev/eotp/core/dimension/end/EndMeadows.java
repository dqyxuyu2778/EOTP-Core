package dev.eotp.core.dimension.end;

import dev.eotp.core.dimension.ForkContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class EndMeadows {
    public static final List<DeferredBlock<CrystalMountainBlocks.Moss>> COATS = List.of(
        "sangnum", "pallidium_full", "pallidium_heavy", "pallidium_thin", "pallidium_tiny").stream()
        .map(name -> ForkContent.BLOCKS.register("betterend/" + name, () -> new CrystalMountainBlocks.Moss())).toList();
    private static final net.minecraft.tags.TagKey<Block> ISLAND_SOIL = net.minecraft.tags.TagKey.create(
        net.minecraft.core.registries.Registries.BLOCK, ForkContent.id("betterend/flower_islet_soil"));
    static boolean isIslandSoil(BlockState state) { return state.is(ISLAND_SOIL); }
    public static final List<DeferredBlock<BushBlock>> PLANTS = List.of("blooming_cooksonia", "salteago", "vaiolush_fern", "fracturn", "creeping_moss").stream()
        .map(name -> ForkContent.BLOCKS.<BushBlock>register("betterend/" + name, () -> new MossPlant(
            BlockBehaviour.Properties.ofFullCopy(Blocks.FERN).lightLevel(s -> name.equals("creeping_moss") ? 11 : 0)))).toList();
    public static final DeferredBlock<LumecornBlock> LUMECORN = ForkContent.BLOCKS.register("betterend/lumecorn", LumecornBlock::new);
    public static final DeferredBlock<Seed> SEED = ForkContent.BLOCKS.register("betterend/lumecorn_seed", () -> new Seed(BlockBehaviour.Properties.ofFullCopy(Blocks.FERN).randomTicks()));

    static class MossPlant extends BushBlock {
        private static final com.mojang.serialization.MapCodec<MossPlant> CODEC = simpleCodec(MossPlant::new);
        MossPlant(Properties properties) { super(properties); }
        @Override protected com.mojang.serialization.MapCodec<? extends BushBlock> codec() { return CODEC; }
        @Override protected boolean mayPlaceOn(BlockState soil, BlockGetter world, BlockPos pos) { return soil.is(CrystalMountainBlocks.END_MOSS.get()) || isIslandSoil(soil); }
    }

    public static final class Seed extends MossPlant implements BonemealableBlock {
        private static final com.mojang.serialization.MapCodec<Seed> CODEC = simpleCodec(Seed::new);
        Seed(Properties props) { super(props); registerDefaultState(defaultBlockState().setValue(BlockStateProperties.AGE_3, 0)); }
        @Override protected com.mojang.serialization.MapCodec<Seed> codec() { return CODEC; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(BlockStateProperties.AGE_3); }
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (random.nextInt(8) == 0) performBonemeal(level, random, pos, state);
        }
        @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) { return true; }
        @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) { return true; }
        @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            int age = state.getValue(BlockStateProperties.AGE_3);
            if (age < 3) level.setBlock(pos, state.setValue(BlockStateProperties.AGE_3, age + 1), 2);
            else new Lumecorn().place(new FeaturePlaceContext<>(java.util.Optional.empty(), level, level.getChunkSource().getGenerator(), random, pos, NoneFeatureConfiguration.INSTANCE));
        }
    }

    public static void register(IEventBus bus) {
        COATS.forEach(ForkContent.ITEMS::registerSimpleBlockItem);
        PLANTS.forEach(ForkContent.ITEMS::registerSimpleBlockItem);
        ForkContent.ITEMS.registerSimpleBlockItem(SEED);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS) {
                COATS.forEach(block -> e.accept(block.get()));
                PLANTS.forEach(plant -> e.accept(plant.get()));
                e.accept(SEED.get());
            }
        });
    }
}
