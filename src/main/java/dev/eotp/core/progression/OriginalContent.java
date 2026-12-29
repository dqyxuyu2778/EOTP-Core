package dev.eotp.core.progression;

import com.google.gson.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

/** Source identities come from the supplying mod files, never from the merged datapack namespace. */
record OriginalContent(Map<ResourceLocation,Integer> research, Set<ResourceLocation> flags,
                       Set<ResourceLocation> aspects, Set<ResourceLocation> advancements,
                       Set<ResourceLocation> bookRecipes) {
    private static final String THAUM = "thaumaturge";
    private static final Set<ResourceLocation> DRAGON_ASPECTS = Set.of(
            ResourceLocation.parse("iceandfire:draco"), ResourceLocation.parse("iceandfire:mythus"));

    static OriginalContent installed() throws IOException {
        var thaum = ModList.get().getModFileById(THAUM);
        var spectrum = ModList.get().getModFileById("spectrum");
        return read(thaum.getFile().findResource("data"),
                spectrum == null ? null : spectrum.getFile().findResource("data"));
    }

    static OriginalContent read(Path thaum, Path spectrum) throws IOException {
        var entries = new LinkedHashMap<ResourceLocation,Integer>();
        var clues = new LinkedHashSet<ResourceLocation>();
        var aspects = new LinkedHashSet<>(DRAGON_ASPECTS);
        var advancements = new LinkedHashSet<ResourceLocation>();
        var recipes = new LinkedHashSet<ResourceLocation>();
        visit(thaum, THAUM, "thaumaturge/research_entry", true, (id, json) -> {
            var stages = json.getAsJsonArray("stages");
            entries.put(id, stages.size());
            addFlags(clues, json, "parents");
            addFlags(clues, json, "siblings");
            for (var stage : stages) addFlags(clues,stage.getAsJsonObject(),"required_research");
            if (json.has("addenda")) for (var addendum : json.getAsJsonArray("addenda"))
                addFlags(clues,addendum.getAsJsonObject(),"required_research");
        });
        clues.removeAll(entries.keySet());
        visit(thaum, THAUM, "thaumaturge/aspect", false, (id, ignored) -> aspects.add(id));
        // Thaumaturge also generates some of its stonecutting advancements in minecraft:.
        for (String namespace : List.of(THAUM,"minecraft")) {
            visit(thaum, namespace, "advancement", true, (id,json) -> {
                advancements.add(id);
                if (json.has("rewards") && json.getAsJsonObject("rewards").has("recipes")) {
                    for (var key : json.getAsJsonObject("rewards").getAsJsonArray("recipes"))
                        recipes.add(ResourceLocation.parse(key.getAsString()));
                }
            });
        }
        if (spectrum != null) visit(spectrum, "spectrum", "advancement", false,
                (id, ignored) -> advancements.add(id));
        if (entries.isEmpty() || aspects.size()==DRAGON_ASPECTS.size()
                || (spectrum!=null && advancements.stream().noneMatch(id -> id.getNamespace().equals("spectrum"))))
            throw new IOException("Missing upstream research or advancement directory");
        return new OriginalContent(Map.copyOf(entries), Set.copyOf(clues), Set.copyOf(aspects),
                Set.copyOf(advancements), Set.copyOf(recipes));
    }

    private static void addFlags(Set<ResourceLocation> flags, JsonObject json, String field) {
        if (!json.has(field)) return;
        for (var raw : json.getAsJsonArray(field)) {
            if (!raw.isJsonPrimitive()) continue;
            String text = raw.getAsString();
            if (text.startsWith("~")) text = text.substring(1);
            int stage = text.indexOf('@');
            var id = ResourceLocation.tryParse(stage<0 ? text : text.substring(0,stage));
            if (id!=null && THAUM.equals(id.getNamespace())) flags.add(id);
        }
    }

    private static void visit(Path data, String namespace, String dir, boolean parse,
                              BiConsumer<ResourceLocation,JsonObject> visitor) throws IOException {
        Path base = data.resolve(namespace).resolve(dir);
        if (!Files.isDirectory(base)) return;
        try (var paths = Files.walk(base)) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".json") && Files.isRegularFile(p)).toList()) {
                String file = base.relativize(path).toString().replace('\\','/');
                var id = ResourceLocation.fromNamespaceAndPath(namespace, file.substring(0,file.length()-5));
                visitor.accept(id, parse ? JsonParser.parseString(Files.readString(path)).getAsJsonObject() : null);
            }
        }
    }
}
