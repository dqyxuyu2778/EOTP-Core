package dev.eotp.core.integration.crystals;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;

/** Read and validate the complete overlay before touching any deferred register. */
record CrystalCatalog(Map<String, Crystal> crystals, Map<String, Cluster> clusters,
                      Map<String, Mother> mothers, Map<ResourceLocation, ResourceLocation> replacements) {
    static final CrystalCatalog EMPTY = new CrystalCatalog(Map.of(), Map.of(), Map.of(), Map.of());

    record Crystal(String id, String mod, String en, String zh, String item, String itemModel) {
        String itemId() { return item != null ? item : "eotp_core:" + CrystalTypes.shard(id); }
    }

    record Cluster(String id, String crystal, String mod, String drop, String clusterModel,
                   String crossTexture, String color, List<String> budTextures, List<String> budModels,
                   String inventoryModel, List<String> budItemTextures, boolean rainbow, String nativeMature) {
        Cluster {
            if (budTextures != null) budTextures = List.copyOf(budTextures);
            if (budModels != null) budModels = List.copyOf(budModels);
            if (budItemTextures != null) budItemTextures = List.copyOf(budItemTextures);
        }
    }

    record Mother(String id, String cluster, String mod, String en, String zh, String model, String texture,
                  String color, String inventoryModel, int chance, String decayTo, int decayChance, boolean rainbow) {}

    private record Replacement(String from, String to, String mod) {}

    static CrystalCatalog load(Path builtin, Path external, Map<String, List<JsonObject>> scripts,
                               Predicate<String> active) {
        var reader = new Reader(active);
        reader.readCatalog(builtin);
        reader.readCatalog(external);
        for (String kind : List.of("types", "clusters", "mothers", "replacements")) {
            int ordinal = 0;
            for (var json : scripts.getOrDefault(kind, List.of())) {
                String source = "KubeJS " + kind + "[" + ordinal++ + "] " + json.get("id");
                try {
                    reader.readDefinition(kind, json, source);
                } catch (RuntimeException ex) {
                    throw invalid(source, ex);
                }
            }
        }
        reader.validateLinks();
        // Preserve registration order and the original position of overridden IDs.
        return new CrystalCatalog(Collections.unmodifiableMap(reader.crystals), Collections.unmodifiableMap(reader.clusters),
                Collections.unmodifiableMap(reader.mothers), Collections.unmodifiableMap(reader.replacements));
    }

    private static IllegalArgumentException invalid(String source, Exception cause) {
        return new IllegalArgumentException("Invalid crystal definition " + source + ": " + cause.getMessage(), cause);
    }

    private static final class Reader {
        private static final Gson GSON = new Gson();
        private static final Pattern ID = Pattern.compile("[a-z0-9_]+");
        private static final Pattern COLOR = Pattern.compile("#[0-9a-fA-F]{6}");
        private final Map<String, Crystal> crystals = new LinkedHashMap<>();
        private final Map<String, Cluster> clusters = new LinkedHashMap<>();
        private final Map<String, Mother> mothers = new LinkedHashMap<>();
        private final Map<ResourceLocation, ResourceLocation> replacements = new LinkedHashMap<>();
        private final Map<String, String> origins = new HashMap<>();
        private final Predicate<String> active;

        Reader(Predicate<String> active) { this.active = active; }

        private void validateLinks() {
            for (var cluster : clusters.values()) {
                if (!crystals.containsKey(cluster.crystal())) {
                    throw new IllegalArgumentException(origins.get("clusters/" + cluster.id())
                            + ": unknown crystal type " + cluster.crystal() + " for cluster " + cluster.id());
                }
            }
            for (var mother : mothers.values()) {
                if (!clusters.containsKey(mother.cluster())) {
                    throw new IllegalArgumentException(origins.get("mothers/" + mother.id())
                            + ": unknown cluster " + mother.cluster() + " for mother " + mother.id());
                }
            }
            replacements.forEach((from, to) -> {
                if (replacements.containsKey(to)) {
                    throw new IllegalArgumentException(origins.get("replacements/" + from)
                            + ": chained replacements are ambiguous: " + from + " -> " + to + " -> " + replacements.get(to));
                }
            });
        }

        private static void validateId(String key) {
            if (key == null || !ID.matcher(key).matches()) throw new IllegalArgumentException("Invalid definition ID: " + key);
        }
        private static void requireOne(String fields, String... values) {
            if (Arrays.stream(values).filter(Objects::nonNull).count() != 1)
                throw new IllegalArgumentException("Expected exactly one of " + fields);
        }
        private static void resource(String value) { if (value != null) ResourceLocation.parse(value); }
        private static void validateColor(String value) {
            if (value != null && !COLOR.matcher(value).matches()) throw new IllegalArgumentException("Expected #RRGGBB: " + value);
        }
        private static void stages(List<String> refs) {
            if (refs == null) return;
            if (refs.size() != CrystalTypes.BUD_SIZES.size()) throw new IllegalArgumentException("Expected small, medium and large bud resources");
            refs.forEach(ref -> ResourceLocation.parse(ref));
        }

        private void readDefinition(String kind, JsonObject json, String source) {
            if (json.has("mod") && !active.test(json.get("mod").getAsString())) return;
            if (!kind.equals("replacements")) validateId(json.get("id").getAsString());
            switch (kind) {
                case "types" -> {
                    Crystal c = GSON.fromJson(json, Crystal.class);
                    requireOne("item, itemModel", c.item(), c.itemModel());
                    resource(c.item()); resource(c.itemModel());
                    Objects.requireNonNull(c.en(), "en"); Objects.requireNonNull(c.zh(), "zh");
                    crystals.put(c.id(), c);
                }
                case "clusters" -> {
                    Cluster c = GSON.fromJson(json, Cluster.class);
                    validateId(c.crystal());
                    ResourceLocation.parse(Objects.requireNonNull(c.drop(), "drop"));
                    requireOne("clusterModel, crossTexture, color, nativeMature", c.clusterModel(), c.crossTexture(), c.color(), c.nativeMature());
                    if (c.nativeMature() != null) {
                        resource(c.nativeMature());
                        if ((c.budTextures() == null && c.budModels() == null) || c.rainbow() || c.inventoryModel() != null)
                            throw new IllegalArgumentException("External mature clusters require three bud textures or models and keep their native rendering");
                    }
                    validateColor(c.color()); resource(c.clusterModel()); resource(c.crossTexture());
                    if (c.budModels() != null && c.budTextures() != null) throw new IllegalArgumentException("Use budModels or budTextures");
                    stages(c.budModels()); stages(c.budTextures()); stages(c.budItemTextures()); resource(c.inventoryModel());
                    clusters.put(c.id(), c);
                    origins.put("clusters/" + c.id(), source);
                }
                case "mothers" -> {
                    Mother m = GSON.fromJson(json, Mother.class);
                    validateId(m.cluster()); requireOne("model, texture, color", m.model(), m.texture(), m.color());
                    validateColor(m.color()); resource(m.model()); resource(m.texture()); resource(m.inventoryModel()); resource(m.decayTo());
                    if (m.chance()<1 || (m.decayTo()!=null && m.decayChance()<1)) throw new IllegalArgumentException("Growth and decay intervals must be positive");
                    Objects.requireNonNull(m.en(), "en"); Objects.requireNonNull(m.zh(), "zh");
                    mothers.put(m.id(), m);
                    origins.put("mothers/" + m.id(), source);
                }
                case "replacements" -> {
                    Replacement r = GSON.fromJson(json, Replacement.class);
                    ResourceLocation from = ResourceLocation.parse(r.from()), to = ResourceLocation.parse(r.to());
                    if (from.equals(to)) throw new IllegalArgumentException("Cannot replace a block with itself: " + from);
                    replacements.put(from, to);
                    origins.put("replacements/" + from, source);
                }
                default -> throw new IllegalArgumentException("Unknown crystal definition group " + kind);
            }
        }

        private void readFile(Path path, String kind, String defaultId, String type) {
            try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                if (!json.has("id")) json.addProperty("id", defaultId);
                if ("clusters".equals(kind) && !json.has("crystal")) json.addProperty("crystal", type);
                readDefinition(kind, json, path.toString());
            } catch (IOException | RuntimeException ex) {
                throw invalid(path.toString(), ex);
            }
        }

        private void readFolder(Path folder, String kind, String type) throws IOException {
            if (!Files.isDirectory(folder)) return;
            try (var paths = Files.list(folder)) {
                for (Path path : paths.filter(Files::isRegularFile).filter(p -> p.getFileName().toString().endsWith(".json")).sorted().toList()) {
                    String file = path.getFileName().toString();
                    readFile(path, kind, file.substring(0, file.length() - 5), type);
                }
            }
        }

        private void readCatalog(Path root) {
            if (!Files.isDirectory(root)) return;
            try (var paths = Files.list(root)) {
                for (Path folder : paths.filter(Files::isDirectory).sorted().toList()) {
                    String type = folder.getFileName().toString();
                    if ("replacements".equals(type)) {
                        readFolder(folder, "replacements", null);
                        continue;
                    }
                    Path definition = folder.resolve("type.json");
                    if (Files.isRegularFile(definition)) readFile(definition, "types", type, type);
                    readFolder(folder.resolve("clusters"), "clusters", type);
                    readFolder(folder.resolve("mothers"), "mothers", type);
                }
            } catch (IOException ex) { throw new UncheckedIOException(ex); }
        }
    }
}
