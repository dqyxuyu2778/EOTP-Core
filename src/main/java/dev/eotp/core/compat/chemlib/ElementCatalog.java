package dev.eotp.core.compat.chemlib;

import com.google.gson.JsonObject;
import java.util.*;
import net.minecraft.resources.ResourceLocation;

/** Startup-only definitions. No dependency on the optional ChemLib or a client class here. */
public final class ElementCatalog {
    public static final ElementCatalog INSTANCE = new ElementCatalog();
    private final Map<String, Builder> pending = new LinkedHashMap<>();
    private volatile Map<String, Definition> published;

    public record Definition(String name, int number, String symbol, int group, int period,
                             String state, String kind, boolean artificial, int rgb,
                             ResourceLocation texture, ResourceLocation ingot, ResourceLocation block) {
        public ResourceLocation id() { return ResourceLocation.fromNamespaceAndPath("chemlib", name); }
        public ResourceLocation model() { return id().withPrefix("item/eotp_elements/"); }
        public String hex() { return String.format(Locale.ROOT, "%06x", rgb); }
        public JsonObject itemModel() {
            var model = new JsonObject();
            model.addProperty("parent", "chemlib:item/builtin_entity");
            return model;
        }
        public JsonObject sampleModel() {
            var model = new JsonObject();
            model.addProperty("parent", "chemlib:item/element_" + state + "_model");
            var layers = new JsonObject();
            layers.addProperty("layer0", texture.toString());
            model.add("textures", layers);
            return model;
        }
    }

    private static String key(String name) {
        String path = name.startsWith("chemlib:") ? name.substring(8) : name;
        if (!path.matches("[a-z0-9][a-z0-9_]*"))
            throw new IllegalArgumentException("Use a ChemLib element path such as malonium, got " + name);
        return path;
    }

    public Builder create(String name) {
        if (frozen()) throw new IllegalStateException("Element registration is closed. Restart the game.");
        var id = key(name);
        var builder = new Builder(id);
        if (pending.putIfAbsent(id, builder) != null)
            throw new IllegalArgumentException("Duplicate ChemLib element: " + id);
        return builder;
    }

    public static final class Builder {
        private final String name;
        private int number, group, period, rgb = 0xffffff;
        private String symbol, state = "solid", kind = "metal";
        private boolean artificial = true;
        private ResourceLocation texture, ingot, block;

        private Builder(String name) { this.name = name; }
        public Builder atomicNumber(int value) { number = value; return this; }
        public Builder abbreviation(String value) { symbol = value; return this; }
        public Builder group(int value) { group = value; return this; }
        public Builder period(int value) { period = value; return this; }
        public Builder matterState(String value) { state = value.toLowerCase(Locale.ROOT); return this; }
        public Builder metalType(String value) { kind = value.toLowerCase(Locale.ROOT); return this; }
        public Builder artificial(boolean value) { artificial = value; return this; }
        public Builder color(int value) { rgb = value; return this; }
        /** Optional pre-coloured contents. When omitted ChemLib tints its own texture. */
        public Builder texture(String id) { texture = ResourceLocation.parse(id); return this; }
        public Builder ingot(String id) { ingot = ResourceLocation.parse(id); return this; }
        public Builder block(String id) { block = ResourceLocation.parse(id); return this; }

        private Definition build() {
            if (number < 1 || symbol == null || !symbol.matches("[A-Z][a-z]{0,2}"))
                throw new IllegalArgumentException(name + " needs an atomic number and an abbreviation like Ma");
            if (rgb < 0 || rgb > 0xffffff) throw new IllegalArgumentException(name + " needs a 24-bit RGB colour");
            if (!Set.of("solid", "liquid", "gas").contains(state) || !Set.of("metal", "metalloid", "nonmetal").contains(kind))
                throw new IllegalArgumentException(name + " has an invalid matterState or metalType");
            if (group < 0 || group > 18 || period < 0)
                throw new IllegalArgumentException(name + " has an invalid group or period");
            // Virtual rows do not overlap ChemLib's seven fixed vanilla rows.
            int offset = Math.max(0, number - 119);
            return new Definition(name, number, symbol, group == 0 ? 1 + offset % 18 : group,
                    period == 0 ? 8 + offset / 18 : period, state, kind, artificial, rgb, texture, ingot, block);
        }
    }

    public boolean frozen() { return published != null; }

    /** Validate the entire batch before mutating any deferred registers. */
    synchronized Collection<Definition> freeze(JsonObject vanilla, Set<String> occupied) {
        if (frozen()) throw new IllegalStateException("ChemLib element catalog already frozen");
        var ids = new HashSet<>(occupied);
        var numbers = new HashSet<Integer>();
        var symbols = new HashSet<String>();
        for (var raw : vanilla.getAsJsonArray("elements")) {
            var nativeElement = raw.getAsJsonObject();
            ids.add(nativeElement.get("name").getAsString());
            numbers.add(nativeElement.get("atomic_number").getAsInt());
            symbols.add(nativeElement.get("abbreviation").getAsString());
        }
        var result = new LinkedHashMap<String, Definition>();
        for (var builder : pending.values()) {
            Definition d = builder.build();
            if (!ids.add(d.name())) throw new IllegalArgumentException("ChemLib item already registered: " + d.name());
            if (!numbers.add(d.number())) throw new IllegalArgumentException(d.name() + " reuses atomic number " + d.number());
            if (!symbols.add(d.symbol())) throw new IllegalArgumentException(d.name() + " reuses symbol " + d.symbol());
            result.put(d.name(), d);
        }
        pending.clear();
        published = Collections.unmodifiableMap(result);
        return published.values();
    }

    public Collection<Definition> definitions() {
        var registry = published;
        return registry == null ? List.of() : registry.values();
    }

    private Definition resolve(String name) {
        String id = key(name);
        var registry = published;
        if (registry == null) throw new IllegalStateException("ChemLib element lookup is available after startup");
        var definition = registry.get(id);
        if (definition == null) throw new IllegalArgumentException("Not a scripted ChemLib element: " + id);
        return definition;
    }

    /** KubeJS recipe bindings. These return the existing IDs, never new items. */
    public static final class Links {
        private final ElementCatalog catalog;
        public Links(ElementCatalog catalog) { this.catalog = catalog; }
        public String element(String name) { return catalog.resolve(name).id().toString(); }
        public String ingot(String name) { return Objects.toString(catalog.resolve(name).ingot(), null); }
        public String block(String name) { return Objects.toString(catalog.resolve(name).block(), null); }
    }
}
