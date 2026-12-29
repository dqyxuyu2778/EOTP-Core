package dev.eotp.core.fusion;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;

/** One startup definition creates one physical injector and one ingredient type. */
record FusionCatalog(Map<ResourceLocation, Definition> definitions) {
    private static final Pattern KEY = Pattern.compile("[a-z0-9][a-z0-9_]*");
    private static final Pattern COLOR = Pattern.compile("#[0-9a-fA-F]{6}");
    private static final Set<String> FIELDS = Set.of("id", "zh", "en", "model", "texture", "particle",
            "supports", "effect", "colors", "tint");
    static final String DIRECTORY = "fusion_injectors";

    record Definition(ResourceLocation id, String zh, String en, ResourceLocation model,
                      ResourceLocation texture, ResourceLocation particle, List<ResourceLocation> supports,
                      FusionStyle style, int tint) {
        Definition { supports = List.copyOf(supports); }
        String path() { return id.getPath() + "_injector"; }
        ResourceLocation block() { return id.withSuffix("_injector"); }
        boolean accepts(ResourceLocation required) { return supports.contains(required); }
    }

    FusionCatalog { definitions = Collections.unmodifiableMap(new LinkedHashMap<>(definitions)); }

    static ResourceLocation typeId(String raw) {
        String key = raw.startsWith("eotp_core:") ? raw.substring("eotp_core:".length()) : raw;
        if (!KEY.matcher(key).matches() || key.endsWith("_injector"))
            throw new IllegalArgumentException("Expected a fusion type such as apple or eotp_core:apple, got " + raw);
        return ResourceLocation.fromNamespaceAndPath("eotp_core", key);
    }

    static FusionCatalog load(Path builtin, Path config, Path kubeData, List<JsonObject> scripts) {
        var types = new LinkedHashMap<ResourceLocation, Definition>();
        var origins = new HashMap<ResourceLocation,String>();
        for (var root : List.of(builtin, config, kubeData)) {
            if (!Files.exists(root)) continue;
            if (!Files.isDirectory(root)) throw new IllegalArgumentException("Not a fusion injector directory: " + root);
            try (var paths = Files.walk(root)) {
                for (var file : paths.filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().endsWith(".json")).sorted().toList()) {
                    try (var in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                        add(types, origins, JsonParser.parseReader(in).getAsJsonObject(), file.toString());
                    } catch (RuntimeException e) {
                        throw new IllegalArgumentException("Invalid fusion injector in " + file + ": " + e.getMessage(), e);
                    }
                }
            } catch (IOException ex) {
                throw new UncheckedIOException("Cannot read fusion injectors from " + root, ex);
            }
        }
        for (int i = 0; i < scripts.size(); i++) {
            String origin = "EOTPProcessingEvents.fusionInjector[" + i + "]";
            try {
                add(types, origins, scripts.get(i), origin);
            } catch (RuntimeException ex) {
                throw new IllegalArgumentException(origin + ": " + ex.getMessage(), ex);
            }
        }
        if (types.isEmpty()) throw new IllegalStateException("No fusion injector definitions found in " + builtin);
        for (var def : types.values()) {
            for (var target : def.supports()) if (!types.containsKey(target))
                throw new IllegalArgumentException(origins.get(def.id()) + ": " + def.id() + " supports missing type " + target);
        }
        return new FusionCatalog(types);
    }

    private static void add(Map<ResourceLocation,Definition> types, Map<ResourceLocation,String> origins,
                            JsonObject json, String origin) {
        var def = parse(json);
        String previous = origins.putIfAbsent(def.id(), origin);
        if (previous != null) throw new IllegalArgumentException("Duplicate fusion injector " + def.id() + ", already declared in " + previous);
        types.put(def.id(), def);
    }

    private static String string(com.google.gson.JsonElement value, String field) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString() || value.getAsString().isBlank())
            throw new IllegalArgumentException("Expected nonempty string for " + field);
        return value.getAsString();
    }
    private static int color(com.google.gson.JsonElement value, String field) {
        String hex = string(value, field);
        if (!COLOR.matcher(hex).matches()) throw new IllegalArgumentException("Expected #RRGGBB for " + field + ", got " + hex);
        return Integer.parseInt(hex.substring(1), 16);
    }
    private static ResourceLocation resource(JsonObject json, String key) {
        String value = string(json.get(key), key);
        if (!value.contains(":") || value.contains("..") || value.contains("//") || value.endsWith(".png") || value.endsWith(".json"))
            throw new IllegalArgumentException(key + " must be a namespaced resource without file extension: " + value);
        return ResourceLocation.parse(value);
    }

    static Definition parse(JsonObject json) {
        for (String key : json.keySet()) if (!FIELDS.contains(key))
            throw new IllegalArgumentException("Unknown fusion injector field: " + key);
        var id = typeId(string(json.get("id"), "id"));
        var zh = string(json.get("zh"), "zh");
        var en = string(json.get("en"), "en");
        var accepted = new LinkedHashSet<ResourceLocation>();
        accepted.add(id);
        if (json.has("supports")) {
            for (var entry : json.getAsJsonArray("supports"))
                accepted.add(typeId(string(entry, "supports")));
        }
        if (json.has("model") && json.has("texture")) throw new IllegalArgumentException("Choose either model or texture");
        if (json.has("particle") && !json.has("texture")) throw new IllegalArgumentException("particle needs a texture");
        var texture = json.has("texture") ? resource(json,"texture") : null;
        var particle = json.has("particle") ? resource(json,"particle") : texture;
        var model = json.has("model") ? resource(json,"model") : texture == null ?
                ResourceLocation.parse("eotp_core:block/aurora_injector") : id.withPrefix("block/fusion_generated/");
        var mode = json.has("effect") ? FusionStyle.Mode.valueOf(string(json.get("effect"),"effect").toUpperCase(Locale.ROOT))
                                     : FusionStyle.Mode.AURORA;
        if (!json.has("colors") || !json.get("colors").isJsonArray() || json.getAsJsonArray("colors").size()!=4)
            throw new IllegalArgumentException("colors must contain four #RRGGBB entries");
        var colors = json.getAsJsonArray("colors");
        var style = new FusionStyle(mode, color(colors.get(0),"colors[0]"), color(colors.get(1),"colors[1]"),
                color(colors.get(2),"colors[2]"), color(colors.get(3),"colors[3]"));
        return new Definition(id, zh, en, model, texture, particle, List.copyOf(accepted), style,
                json.has("tint") ? color(json.get("tint"),"tint") : style.primary());
    }
}
