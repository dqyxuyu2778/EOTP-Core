package dev.eotp.core.dimension.ecology.carver;

import dev.eotp.core.dimension.eden.OpenSimplexNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

record CaveSurface(String name) {
    static final TagKey<Biome> CAVES = TagKey.create(Registries.BIOME, ResourceLocation.parse("betterend:betterend/is_end_cave"));
    private static final OpenSimplexNoise WALL = new OpenSimplexNoise("jade_cave".hashCode());
    private static final OpenSimplexNoise DEPTH = new OpenSimplexNoise("depth_noise".hashCode());

    static CaveSurface forBiome(Holder<Biome> biome) {
        if (!biome.is(CAVES)) return null;
        return biome.unwrapKey().map(key -> new CaveSurface(key.location().getPath())).orElse(null);
    }
    private static BlockState material(String path) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("betterend:betterend/basic/" + path)).defaultBlockState();
    }
    BlockState getWall(BlockPos pos) {
        if (!name.endsWith("/jade_cave")) return null;
        double depth = DEPTH.eval(pos.getX() * .02, pos.getZ() * .02) * .2 + .5;
        int layer = Math.abs(Mth.floor((pos.getY() + WALL.eval(pos.getX() * .2, pos.getZ() * .2) * 1.5) * depth + .5)) % 3;
        return material(switch(layer) { case 0 -> "virid_jadestone"; case 1 -> "azure_jadestone"; default -> "sandy_jadestone"; });
    }
    BlockState getCeil(BlockPos pos) {
        return name.endsWith("/lush_aurora_cave") ? material("cave_moss") : null;
    }
    BlockState getTopMaterial() {
        return name.contains("/lush_") ? material("cave_moss") : Blocks.END_STONE.defaultBlockState();
    }
}
