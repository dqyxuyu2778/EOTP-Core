package dev.eotp.core.integration.crystals;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.*;
import java.util.function.Function;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises the actual vanilla recipe manager and canonical block states in an isolated test JVM. */
class InfusionIndexTest {
    private static final BlockPos CENTER = new BlockPos(15, 30, -1);
    private static final BlockPos ORIGIN = CENTER.west();
    private static Block first, second, third, normal, result, other;

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("crystal_qa", path);
    }

    private static Block parent(String id) {
        var spec = new CrystalCatalog.Mother(id, "normal", null, id, id, null, null, "#445566",
                null, 5, null, 0, false);
        return Registry.register(BuiltInRegistries.BLOCK, id(id), new CrystalTypes.MotherBlock(spec));
    }

    @BeforeAll @SuppressWarnings("deprecation")
    static void fixtures() {
        if (first != null) return;
        SharedConstants.tryDetectVersion();
        if (LoadingModList.get() == null) LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        if (ModList.get() == null) ModList.of(List.of(), List.of());
        Bootstrap.bootStrap();
        var blocks = (MappedRegistry<Block>) BuiltInRegistries.BLOCK;
        blocks.unfreeze();
        try {
            first = parent("prismarite");
            second = parent("aurora");
            third = parent("third");
            normal = Registry.register(blocks, id("normal"), new CrystalTypes.Mature("normal"));
            result = Registry.register(blocks, id("certus"), new CrystalTypes.Mature("certus"));
            other = Registry.register(blocks, id("other"), new CrystalTypes.Mature("other"));
        } finally {
            blocks.freeze();
        }
        var types = (MappedRegistry<RecipeType<?>>) BuiltInRegistries.RECIPE_TYPE;
        types.unfreeze();
        try {
            Registry.register(types, ResourceLocation.fromNamespaceAndPath("eotp_core", "crystal_infusion"),
                    new RecipeType<InfusionRecipe>() {});
            Registry.register(types, ResourceLocation.fromNamespaceAndPath("eotp_core", "crystal_depth_growth"),
                    new RecipeType<DepthGrowthRecipe>() {});
        } finally {
            types.freeze();
        }
    }

    private static RecipeHolder<InfusionRecipe> recipe(String name, Block a, Block b, Block out, double chance) {
        return new RecipeHolder<>(id(name), new InfusionRecipe(a, b, out, chance));
    }

    @Test void canonicalStatesMatchWithPropertiesOf() {
        // These isolated fixture registrations do not run NeoForge's normal block bake callback.
        result.getStateDefinition().getPossibleStates().forEach(s -> s.initCache());
        var changes = CrystalTypes.replacementStates(Map.of(Blocks.AMETHYST_CLUSTER, result, Blocks.BUDDING_AMETHYST, first));
        assertEquals(13, changes.size());
        assertSame(first.defaultBlockState(), changes.get(Blocks.BUDDING_AMETHYST.defaultBlockState()));
        assertNull(changes.get(Blocks.STONE.defaultBlockState()));
        for (var face : Direction.values()) {
            for (boolean water : List.of(false, true)) {
                var old = Blocks.AMETHYST_CLUSTER.defaultBlockState()
                        .setValue(BlockStateProperties.FACING, face).setValue(BlockStateProperties.WATERLOGGED, water);
                assertSame(result.withPropertiesOf(old), changes.get(old));
                assertSame(face, changes.get(old).getValue(BlockStateProperties.FACING));
                assertEquals(water, changes.get(old).getValue(BlockStateProperties.WATERLOGGED));
                assertEquals(water, !changes.get(old).getFluidState().isEmpty());
            }
        }
    }

    @Test void reloadReplacesEvenSameRecipeIdAndSameManager() {
        var manager = new RecipeManager(null);
        assertTrue(InfusionIndex.routes(manager, first).isEmpty());
        manager.replaceRecipes(List.of(recipe("a", first, second, result, 0.25)));
        var routes = InfusionIndex.routes(manager, first);
        assertEquals(1, routes.size());
        assertSame(routes, InfusionIndex.routes(manager, first));
        assertSame(second, routes.getFirst().partner());
        assertSame(first, InfusionIndex.routes(manager, second).getFirst().partner());
        assertTrue(InfusionIndex.routes(manager, third).isEmpty());
        manager.replaceRecipes(List.of(recipe("a", first, third, other, 1.0)));
        assertTrue(InfusionIndex.routes(manager, second).isEmpty());
        assertSame(other, InfusionIndex.routes(manager, first).getFirst().cluster());
        assertEquals(1.0, InfusionIndex.routes(manager, first).getFirst().chance());
        manager.replaceRecipes(List.of());
        assertTrue(InfusionIndex.routes(manager, first).isEmpty());
    }

    @Test void unrelatedMothersSkipAllReadsAndSingleRuleStopsAtMatch() {
        var manager = new RecipeManager(null);
        manager.replaceRecipes(List.of(recipe("a", first, second, result, 1)));
        var rng = RandomSource.create(7);
        assertSame(normal, InfusionIndex.choose(InfusionIndex.routes(manager, third), ORIGIN, CENTER, normal, rng,
                p -> fail("no recipe for this mother")));
        int[] n = {0};
        var routes = InfusionIndex.routes(manager, first);
        assertSame(result, InfusionIndex.choose(routes, ORIGIN, CENTER, normal, rng, p -> { n[0]++; return second; }));
        assertEquals(1, n[0]);
        n[0] = 0;
        assertSame(normal, InfusionIndex.choose(routes, ORIGIN, CENTER, normal, rng, p -> {
            assertNotEquals(ORIGIN, p);
            n[0]++;
            return null;
        }));
        assertEquals(5, n[0]);
    }

    @Test void sameParentRequiresASecondPositionAndOnlyOneVote() {
        var manager = new RecipeManager(null);
        manager.replaceRecipes(List.of(recipe("same", first, first, result, 1)));
        var routes = InfusionIndex.routes(manager, first);
        assertEquals(1, routes.size());
        var rng = RandomSource.create(1);
        assertSame(normal, InfusionIndex.choose(routes, ORIGIN, CENTER, normal, rng, p -> p.equals(ORIGIN) ? first : null));
        assertSame(result, InfusionIndex.choose(routes, ORIGIN, CENTER, normal, rng, p -> first));
    }

    // Deliberately independent oracle for the previous recipe-order reservoir sampling.
    private static Block original(List<RecipeHolder<InfusionRecipe>> all, Block parent,
                                  Function<BlockPos, Block> read, RandomSource random) {
        Set<Block> neighbors = new HashSet<>();
        for (var face : Direction.values()) {
            var position = CENTER.relative(face);
            if (ORIGIN.equals(position)) continue;
            var block = read.apply(position);
            if (block instanceof CrystalTypes.MotherBlock) neighbors.add(block);
        }
        InfusionRecipe selected = null;
        int votes = 0;
        for (var holder : all) {
            var r = holder.value();
            if ((r.first() == parent && neighbors.contains(r.second()))
                    || (r.second() == parent && neighbors.contains(r.first()))) {
                if (++votes == 1 || random.nextInt(votes) == 0) selected = r;
            }
        }
        return selected != null && random.nextDouble() < selected.chance() ? selected.cluster() : normal;
    }

    @Test void equivalentResultsAndRandomStreamWithRepeatedNeighborsAndCompetingRecipes() {
        var manager = new RecipeManager(null);
        var rules = List.of(recipe("a", first, second, result, 0.25),
                recipe("b", third, first, other, 1), recipe("c", second, first, other, 0.75),
                recipe("d", first, first, result, 0), recipe("e", second, third, result, 0.2));
        var rng = RandomSource.create(20261214L);
        Block[] neighbors = {first, second, second, third, null, Blocks.STONE};
        Block[] sources = {first, second, third};
        for (int count=1; count<=rules.size(); count++) {
            var active = rules.subList(0, count);
            manager.replaceRecipes(List.copyOf(active));
            for (int i=0; i<4096; ++i) {
                Block mother = sources[i % sources.length];
                Map<BlockPos,Block> nearby = new HashMap<>();
                for (Direction d : Direction.values()) nearby.put(CENTER.relative(d), neighbors[rng.nextInt(neighbors.length)]);
                nearby.put(ORIGIN, mother);
                long seed = rng.nextLong();
                var before = RandomSource.create(seed);
                var after = RandomSource.create(seed);
                var wanted = original(active, mother, nearby::get, before);
                var actual = InfusionIndex.choose(InfusionIndex.routes(manager, mother), ORIGIN, CENTER, normal, after, nearby::get);
                assertSame(wanted, actual);
                assertEquals(before.nextLong(), after.nextLong());
            }
        }
    }

    private static DepthGrowthRecipe statRule(Block output, DepthGrowthRecipe.Stat stat) {
        return new DepthGrowthRecipe(first, Optional.empty(), Integer.MIN_VALUE, Integer.MAX_VALUE,
                output, 0.1, Optional.of(new DepthGrowthRecipe.Enchanting(stat, 100)));
    }

    @Test void enchantingChoicesUseOneRollAndDisjointIntervals() {
        var rules = List.of(statRule(result, DepthGrowthRecipe.Stat.QUANTA),
                statRule(other, DepthGrowthRecipe.Stat.ARCANA));
        for (int mask = 0; mask < 4; mask++) {
            boolean quanta = (mask & 1) != 0, arcana = (mask & 2) != 0;
            var shelves = new DepthGrowthRecipe.Shelves(quanta ? 100 : 99.99f, arcana ? 100 : 99.99f);
            var site = new DepthGrowthRecipe.Site(first, 180, shelves);
            var expected = RandomSource.create(41292);
            var actual = RandomSource.create(41292);
            for (int i = 0; i < 20000; ++i) {
                var roll = mask == 0 ? 1.0 : expected.nextDouble();
                var wanted = quanta && roll < .1 ? result : arcana && roll < (quanta ? .2 : .1) ? other : normal;
                assertSame(wanted, DepthGrowthRecipe.choose(rules, site, null, normal, actual));
            }
            assertEquals(expected.nextLong(), actual.nextLong(), "random stream for mask " + mask);
        }
        assertSame(normal, DepthGrowthRecipe.choose(rules, new DepthGrowthRecipe.Site(first, 0), null,
                normal, RandomSource.create(1)));
    }

    @Test void constraintsRequireAnInstalledDecoder() {
        var access = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var ops = access.createSerializationContext(JsonOps.INSTANCE);
        var plain = DepthGrowthRecipe.codec(DepthGrowthRecipe.requirementsCodec(null)).codec();
        var rule = statRule(result, DepthGrowthRecipe.Stat.QUANTA);
        var data = plain.encodeStart(ops, rule).getOrThrow().getAsJsonObject();
        assertEquals(rule, plain.parse(ops, data).getOrThrow());
        data.add("requirements", JsonParser.parseString("{\"crystal_qa:entropy\":{\"min\":-5}}"));
        assertTrue(plain.parse(ops, data).error().isPresent());
    }

    @Test void growthIndexReloadAndHeightLimits() {
        var manager = new RecipeManager(null);
        var depth = new DepthGrowthRecipe(first, Optional.empty(), -27, -23, result, .05, Optional.empty());
        manager.replaceRecipes(List.of(new RecipeHolder<>(id("depth"), depth)));
        assertSame(depth, InfusionIndex.growth(manager, first).getFirst());
        assertTrue(InfusionIndex.growth(manager, second).isEmpty());
        for (int y = -28; y <= -22; ++y) {
            assertEquals(y >= -27 && y <= -23, depth.matches(new DepthGrowthRecipe.Site(first, y), null));
        }
        manager.replaceRecipes(List.of());
        assertTrue(InfusionIndex.growth(manager, first).isEmpty());
    }
}
