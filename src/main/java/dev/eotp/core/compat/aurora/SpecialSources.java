package dev.eotp.core.compat.aurora;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import dev.eotp.core.EOTPCore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BiFunction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;

/** Startup-only registration. Content identity is always a ResourceLocation, never a file order. */
public final class SpecialSources {
    private SpecialSources() {}
    private static final String DIR = "special_source";
    private static final List<SourceDefinition> pending = new ArrayList<>();
    record Catalog(List<SpecialSource> types, Map<ResourceLocation,SpecialSource> byId) {
        Catalog(List<SpecialSource> sources) {
            this(List.copyOf(sources), Map.copyOf(sources.stream().collect(java.util.stream.Collectors.toMap(k->k.id,k->k))));
        }
    }
    private static volatile Catalog current = new Catalog(SpecialSource.BUILTINS);
    private static volatile boolean frozen;
    static Catalog catalog() { return current; }
    public static boolean frozen() { return frozen; }
    public static synchronized void register(SourceDefinition definition) {
        if (frozen) throw new IllegalStateException("Special source types are frozen. Use startup scripts and restart.");
        pending.add(Objects.requireNonNull(definition));
    }
    public static void register(JsonObject json) { register(SourceDefinition.parse(json)); }

    static List<SourceDefinition> load(List<SourceDefinition> declarations, Path... roots) {
        var definitions = new TreeMap<ResourceLocation,SourceDefinition>();
        for (var d : declarations) add(definitions,d);
        for (Path root : roots) {
            if (!Files.isDirectory(root)) continue;
            try (var paths = Files.walk(root)) {
                for (Path path : paths.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(".json")).sorted().toList()) {
                    try (var input = Files.newBufferedReader(path)) {
                        add(definitions, SourceDefinition.parse(JsonParser.parseReader(input).getAsJsonObject()));
                    } catch (RuntimeException e) {
                        throw new IllegalArgumentException("Invalid special source in " + path + ": " + e.getMessage(),e);
                    }
                }
            } catch (IOException e) { throw new IllegalStateException("Cannot read " + root,e); }
        }
        return List.copyOf(definitions.values());
    }
    private static void add(Map<ResourceLocation,SourceDefinition> defs, SourceDefinition d) {
        if (SpecialSource.BUILTINS.stream().anyMatch(t->t.id.equals(d.id())) || defs.putIfAbsent(d.id(),d)!=null)
            throw new IllegalArgumentException("Duplicate special source ID " + d.id());
    }
    static Catalog create(List<SourceDefinition> defs, BiFunction<SourceDefinition,Integer,SpecialSource> factory) {
        var types = new ArrayList<>(SpecialSource.BUILTINS);
        for (var d:defs) types.add(factory.apply(d,types.size()+1));
        return new Catalog(types);
    }
    static void attach(IEventBus bus) {
        var components = DeferredRegister.<DataComponentType<?>>create(Registries.DATA_COMPONENT_TYPE,EOTPCore.MOD_ID);
        var particles = DeferredRegister.<ParticleType<?>>create(Registries.PARTICLE_TYPE,EOTPCore.MOD_ID);
        bus.addListener((NewRegistryEvent event) -> {
            synchronized (SpecialSources.class) {
                if (frozen) throw new IllegalStateException("Special source registry initialized twice");
                Path inMod=ModList.get().getModFileById(EOTPCore.MOD_ID).getFile().findResource("data", EOTPCore.MOD_ID, DIR);
                var definitions = load(pending,inMod,
                        FMLPaths.CONFIGDIR.get().resolve(EOTPCore.MOD_ID).resolve(DIR),
                        FMLPaths.GAMEDIR.get().resolve("kubejs/data").resolve(EOTPCore.MOD_ID).resolve(DIR));
                current = create(definitions,(d,state)-> {
                    String path = DIR + "/" + d.id().getNamespace() + "/" + d.id().getPath();
                    return new SpecialSource(d,state,
                            components.register(path,()->DataComponentType.<Long>builder().persistent(Codec.LONG)
                                    .networkSynchronized(ByteBufCodecs.VAR_LONG).build()),
                            particles.register(path,()->new SimpleParticleType(false)));
                });
                pending.clear();
                frozen = true;
            }
        });
        components.register(bus);
        particles.register(bus);
        bus.addListener(SourceAssets::add);
    }
}
