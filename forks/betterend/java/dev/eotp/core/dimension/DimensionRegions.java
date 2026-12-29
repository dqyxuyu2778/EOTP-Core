package dev.eotp.core.dimension;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.JsonOps;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import terrablender.api.*;

final class DimensionRegions {
    private static ResourceKey<Biome> biome(String path) {
        return ResourceKey.create(Registries.BIOME, ForkContent.id(path));
    }
    private static JsonObject resource(String name) {
        try (var in = new InputStreamReader(Objects.requireNonNull(DimensionRegions.class.getResourceAsStream(
                "/dimension_ports/"+name+".json"), name), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        } catch (java.io.IOException ex) { throw new java.io.UncheckedIOException(ex); }
    }
    static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            var routes = resource("biome_routes");
            if (!ModList.get().isLoaded("betterend")) {
                for (var entry : routes.entrySet()) {
                    if (entry.getKey().startsWith("nether/")) continue;
                    var key = biome("betterend/"+entry.getKey());
                    switch (entry.getValue().getAsString()) {
                        case "land" -> { EndBiomeRegistry.registerHighlandsBiome(key,1); EndBiomeRegistry.registerMidlandsBiome(key,1); }
                        case "small_island" -> EndBiomeRegistry.registerIslandBiome(key,1);
                        case "highland" -> EndBiomeRegistry.registerHighlandsBiome(key,1);
                        case "midland" -> EndBiomeRegistry.registerMidlandsBiome(key,1);
                        case "betterend:is_end_cave" -> { /* Carved below the island surface. */ }
                        default -> throw new IllegalStateException(entry.toString());
                    }
                }
                surfaces(SurfaceRuleManager.RuleCategory.END,"betterend");
            }
            if (!ModList.get().isLoaded("betternether")) {
                Regions.register(new Region(biome("betternether/gravel_desert").location(), RegionType.NETHER, 1) {
                    @Override public void addBiomes(Registry<Biome> registry,
                            Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
                        for (var entry : routes.entrySet()) {
                            if (!entry.getKey().startsWith("nether/")) continue;
                            var point = entry.getValue().getAsJsonArray();
                            addBiome(mapper,Climate.parameters(point.get(0).getAsFloat(),point.get(1).getAsFloat(),
                                0F,0F,0F,0F,0F),biome("better"+entry.getKey()));
                        }
                    }
                });
                surfaces(SurfaceRuleManager.RuleCategory.NETHER,"betternether");
            }
        });
    }
    private static void surfaces(SurfaceRuleManager.RuleCategory category, String name) {
        var rule = SurfaceRules.RuleSource.CODEC.parse(JsonOps.INSTANCE,resource(name+"_surfaces")).getOrThrow();
        SurfaceRuleManager.addSurfaceRules(category,category==SurfaceRuleManager.RuleCategory.END?ForkContent.END:ForkContent.NETHER,rule);
    }
}
