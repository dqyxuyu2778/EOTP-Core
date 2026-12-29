package dev.eotp.core.dimension.structure.city;



import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.HashMap;

public class Palettes {
    private static final HashMap<String, CityPalette> REGISTRY = new HashMap<String, CityPalette>();
    private static final ArrayList<CityPalette> PALETTES = new ArrayList<CityPalette>();

    public static final CityPalette EMPTY = register(new CityPalette("empty"));

    public static final CityPalette RED = register(new CityPalette("red")
            .addRoofBlocks(NetherCityRegistry.block("wart_roof"))
            .addRoofSlabs(NetherCityRegistry.block("wart_roof_slab"))
            .addRoofStairs(NetherCityRegistry.block("wart_roof_stairs"))
            .addPlanksBlocks(NetherCityRegistry.block("wart_planks"))
            .addPlanksSlabs(NetherCityRegistry.block("wart_slab"))
            .addPlanksStairs(NetherCityRegistry.block("wart_stairs"))
            .addFences(NetherCityRegistry.block("wart_fence"))
            .addGates(NetherCityRegistry.block("wart_gate"))
            .addWalls(NetherCityRegistry.block("nether_brick_wall"))
            .addLogs(
                    NetherCityRegistry.block("wart_log"),
                    NetherCityRegistry.block("willow_log"),
                    NetherCityRegistry.block("wart_stripped_log")
            )
            .addBark(
                    NetherCityRegistry.block("wart_bark"),
                    NetherCityRegistry.block("willow_bark"),
                    NetherCityRegistry.block("wart_stripped_bark")
            )
            .addStoneBlocks(
                    Blocks.NETHER_BRICKS,
                    Blocks.NETHER_WART_BLOCK,
                    NetherCityRegistry.block("nether_brick_tile_large"),
                    NetherCityRegistry.block("nether_brick_tile_small")
            )
            .addStoneSlabs(
                    Blocks.NETHER_BRICK_SLAB,
                    NetherCityRegistry.block("nether_brick_tile_slab")
            )
            .addStoneStairs(
                    Blocks.NETHER_BRICK_STAIRS,
                    NetherCityRegistry.block("nether_brick_tile_stairs")
            )
            .addGlowingBlocks(
                    Blocks.GLOWSTONE,
                    NetherCityRegistry.block("cincinnasite_lantern")
            )
            .addCeilingLights(
                    Blocks.LANTERN,
                    NetherCityRegistry.block("cincinnasite_lantern_small")
            )
            .addWallLights(
                    Blocks.WALL_TORCH,
                    NetherCityRegistry.block("cincinnasite_lantern_small")
            )
            .addFloorLights(
                    Blocks.TORCH,
                    NetherCityRegistry.block("cincinnasite_lantern_small")
            )
            .addDoors(NetherCityRegistry.block("wart_door"))
            .addTrapdoors(NetherCityRegistry.block("wart_trapdoor"))
            .addGlassBlocks(
                    NetherCityRegistry.block("quartz_glass_framed_red"),
                    NetherCityRegistry.block("quartz_glass_red"),
                    NetherCityRegistry.block("cincinnasite_frame")
            )
            .addGlassPanes(
                    NetherCityRegistry.block("quartz_glass_framed_pane_red"),
                    NetherCityRegistry.block("quartz_glass_pane_red"),
                    NetherCityRegistry.block("cincinnasite_bars")
            )
            .addWoodPlates(NetherCityRegistry.block("wart_plate"))
            .addPotsPanes(NetherCityRegistry.block("brick_pot")));

    private static CityPalette register(CityPalette palette) {
        REGISTRY.put(palette.getName(), palette);
        PALETTES.add(palette);
        return palette;
    }

    public static CityPalette getPalette(String name) {
        CityPalette palette = REGISTRY.get(name);
        return palette == null ? EMPTY : palette;
    }

    public static CityPalette getRandom(RandomSource random) {
        return random.nextBoolean() ? EMPTY : PALETTES.get(random.nextInt(PALETTES.size()));
    }
}
