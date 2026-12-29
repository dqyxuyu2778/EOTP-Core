package dev.eotp.core.integration.soda;

import dev.eotp.core.integration.wood.PlantedCanopy;
import java.lang.reflect.Proxy;
import java.util.*;
import net.minecraft.SharedConstants;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Run the production branch/crown geometry on a bounded in-memory surface. No client or chunk generation. */
class SodaTreeCoverageTest {
    @Test void plantedAndNaturalShapes() throws Exception {
        SharedConstants.tryDetectVersion();
        if (LoadingModList.get() == null) LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        if (ModList.get() == null) ModList.of(List.of(), List.of());
        Bootstrap.bootStrap();
        Map<TagKey<Block>,List<Holder<Block>>> previous = new HashMap<>();
        BuiltInRegistries.BLOCK.getTags().forEach(p -> previous.put(p.getFirst(), p.getSecond().stream().toList()));
        var tags = new HashMap<>(previous);
        tags.put(BlockTags.LOGS, List.of(Blocks.OAK_LOG.builtInRegistryHolder()));
        BuiltInRegistries.BLOCK.bindTags(tags);
        try {
            for (var variant : SodaRealm.Region.values()) {
                for (int seed = 0; seed < 32; seed++) {
                    var wild = generate(variant, seed, false, false);
                    var planted = generate(variant, seed, true, false);
                    assertTrue(planted.get(BlockPos.ZERO).is(Blocks.OAK_LOG));
                    int foliage = 0;
                    for (var e : planted.entrySet()) {
                        var pos = e.getKey();
                        var state = e.getValue();
                        assertTrue(pos.getY() >= 0);
                        assertEquals(wild.get(pos).getBlock(), state.getBlock());
                        if (state.is(Blocks.OAK_LEAVES)) {
                            foliage++;
                            assertFalse(state.getValue(LeavesBlock.PERSISTENT));
                            assertTrue(state.getValue(LeavesBlock.DISTANCE) < 7);
                        }
                        if (state.is(Blocks.OAK_LOG) && (pos.getX() != 0 || pos.getZ() != 0))
                            assertEquals(pos.getX() != 0 ? Direction.Axis.X : Direction.Axis.Z, state.getValue(RotatedPillarBlock.AXIS));
                    }
                    assertTrue(foliage >= 2, variant.id);
                    if (variant == SodaRealm.Region.FANTA) {
                        for (var side : Direction.Plane.HORIZONTAL) {
                            var tip = BlockPos.ZERO.relative(side, 4);
                            assertTrue(planted.keySet().stream().anyMatch(p -> p.getX() == tip.getX() && p.getZ() == tip.getZ()),
                                    "Detached palm frond " + side + " / " + seed);
                        }
                    }
                }
                assertEquals(Map.of(BlockPos.ZERO.above(), Blocks.STONE.defaultBlockState()),
                        generate(variant, 0, true, true));
            }
        } finally {
            BuiltInRegistries.BLOCK.bindTags(previous);
        }
    }

    private static Map<BlockPos,BlockState> generate(SodaRealm.Region region, int seed, boolean planted, boolean blocked)
            throws Exception {
        Map<BlockPos,BlockState> blocks = new HashMap<>();
        if (blocked) blocks.put(BlockPos.ZERO.above(), Blocks.STONE.defaultBlockState());
        var level = (WorldGenLevel) Proxy.newProxyInstance(SodaTreeCoverageTest.class.getClassLoader(), new Class<?>[]{WorldGenLevel.class},
                (unused, method, args) -> switch (method.getName()) {
                    case "getMinBuildHeight" -> -64;
                    case "getMaxBuildHeight" -> 320;
                    case "isOutsideBuildHeight" -> false;
                    case "hasChunkAt" -> true;
                    case "getBlockState" -> blocks.getOrDefault((BlockPos)args[0], Blocks.AIR.defaultBlockState());
                    case "setBlock" -> { blocks.put(((BlockPos)args[0]).immutable(), (BlockState)args[1]); yield true; }
                    default -> throw new AssertionError("Unexpected world access: " + method);
                });
        var log = Blocks.OAK_LOG.defaultBlockState();
        var leaf = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        var palette = Class.forName(SodaLandscapeFeature.class.getName() + "$Palette");
        var paletteFactory = palette.getDeclaredConstructors()[0];
        paletteFactory.setAccessible(true);
        var colors = paletteFactory.newInstance(region, log, log, log, Blocks.GLOWSTONE.defaultBlockState(),
                log, log, leaf, leaf, leaf, Blocks.GLASS.defaultBlockState());
        var land = Class.forName(SodaLandscapeFeature.class.getName() + "$Land");
        var make = land.getDeclaredConstructor(WorldGenLevel.class, BlockPos.class, RandomSource.class);
        make.setAccessible(true);
        var landscape = make.newInstance(level, BlockPos.ZERO, RandomSource.create(seed));
        var canopy = new PlantedCanopy(level, BlockPos.ZERO);
        if (planted) {
            var field = land.getDeclaredField("planted");
            field.setAccessible(true);
            field.set(landscape, canopy);
        }
        var tree = land.getDeclaredMethod("tree", BlockPos.class, palette);
        tree.setAccessible(true);
        tree.invoke(landscape, BlockPos.ZERO, colors);
        if (planted) assertEquals(!blocked, canopy.plant());
        return blocks;
    }

}
