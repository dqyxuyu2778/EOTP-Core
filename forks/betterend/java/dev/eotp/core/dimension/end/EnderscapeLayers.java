package dev.eotp.core.dimension.end;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.dimension.LevelStem;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import terrablender.api.EndBiomeRegistry;
import terrablender.core.TerraBlender;
import terrablender.worldgen.noise.Area;
import terrablender.worldgen.noise.LayeredNoiseUtil;

/** Enderscape's terrain pack supplies a multi-noise End instead of TheEndBiomeSource. */
public final class EnderscapeLayers {
    public interface Source {
        void eotp$setEndLayers(EnderscapeLayers layers);
        EnderscapeLayers eotp$getEndLayers();
    }
    private final Registry<Biome> biomes;
    private final java.util.Map<Holder<Biome>,Area> areas;
    private final Set<Holder<Biome>> possible;

    public static void setup(ServerAboutToStartEvent event) {
        var server = event.getServer();
        var access = server.registryAccess();
        var generator = access.registryOrThrow(Registries.LEVEL_STEM).getOrThrow(LevelStem.END).generator();
        var source = generator.getBiomeSource();
        if (!(source instanceof MultiNoiseBiomeSource) || !(source instanceof Source overlay)) return;
        var current = source.possibleBiomes();
        if (current.stream().noneMatch(biome -> biome.is(key("enderscape:veiled_woodlands")))) return;
        if (access.registryOrThrow(Registries.BIOME).getHolder(key("betterend:betterend/glowing_grasslands")).isEmpty()) return;
        overlay.eotp$setEndLayers(new EnderscapeLayers(access,server.getWorldData().worldGenOptions().seed(),current));
        generator.refreshFeaturesPerStep();
        com.mojang.logging.LogUtils.getLogger().info("Applied TerraBlender End layers to {} ({} possible biomes)", source.getClass().getName(),overlay.eotp$getEndLayers().possible().size());
    }
    private static ResourceKey<Biome> key(String id) {
        return ResourceKey.create(Registries.BIOME,net.minecraft.resources.ResourceLocation.parse(id));
    }
    private EnderscapeLayers(RegistryAccess access,long seed,Set<Holder<Biome>> existing) {
        biomes=access.registryOrThrow(Registries.BIOME);
        var all=new HashSet<>(existing);
        var cfg=TerraBlender.CONFIG;
        var highlands=area(access,seed,cfg.endHighlandsBiomeSize,EndBiomeRegistry.getHighlandsBiomes(),all);
        var midlands=area(access,seed,cfg.endMidlandsBiomeSize,EndBiomeRegistry.getMidlandsBiomes(),all);
        var islands=area(access,seed,cfg.endIslandBiomeSize,EndBiomeRegistry.getIslandBiomes(),all);
        var byBiome=new java.util.HashMap<Holder<Biome>,Area>();
        for(var biome:existing){
            var area=switch(biome.unwrapKey().orElseThrow().location().toString()) {
                case "minecraft:end_highlands","minecraft:the_end","enderscape:magnia_crags","enderscape:veiled_woodlands","enderscape:celestial_grove" -> highlands;
                case "minecraft:end_midlands","minecraft:end_barrens","enderscape:corrupt_barrens" -> midlands;
                case "minecraft:small_end_islands" -> islands;
                default -> null;
            };
            if(area!=null) byBiome.put(biome,area);
        }
        areas=java.util.Map.copyOf(byBiome);
        possible=Set.copyOf(all);
    }
    private Area area(RegistryAccess access,long seed,int size,List<WeightedEntry.Wrapper<ResourceKey<Biome>>> entries,Set<Holder<Biome>> all) {
        for(var entry:entries) if(portBiome(entry.data())) biomes.getHolder(entry.data()).ifPresent(all::add);
        return LayeredNoiseUtil.biomeArea(access,seed,size,entries);
    }
    private static boolean portBiome(ResourceKey<Biome> key) {
        return key.location().getNamespace().equals("betterend") && key.location().getPath().startsWith("betterend/");
    }
    public Set<Holder<Biome>> possible() { return possible; }
    public Holder<Biome> sample(int x,int z,Holder<Biome> previous) {
        int cx=x>>2, cz=z>>2;
        if ((long)cx*cx+(long)cz*cz<=4096) return previous;
        var area=areas.get(previous);
        if (area==null) return previous;
        var selected=biomes.getHolder(area.get(x,z));
        return selected.isPresent() && portBiome(selected.get().key()) ? selected.get() : previous;
    }
}
