package dev.eotp.core.optical;

import com.google.gson.*;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.util.*;
import net.minecraft.resources.ResourceLocation;

/** Loaded before item registration, using the same precedence as fusion injector types. */
public final class LensCatalog {
    public static final String DIRECTORY = "optical_lens";
    public static final String ARCANA = "eotp_core:arcana";
    public static final String MANA_ALUMINUM = "eotp_core:mana_aluminum";
    public static final String URANIUM = "eotp_core:irradiant_mana_uranium";
    public static final String TRICOLOR = "eotp_core:tricolor";

    public record Lens(String id, String attribute, int color, List<Integer> bands, String zh, String en, String texture) {
        public Lens { bands = List.copyOf(bands); }
        public int frequency() { return attribute.hashCode() | Integer.MIN_VALUE; }
    }

    private final Map<String,Lens> items;
    private final Map<String,Lens> attributes;

    private LensCatalog(Map<String,Lens> all) { this(all, List.of()); }

    // Component-based variants must participate in beam validation and channel collision
    // detection, but never in the per-id item registry or KubeJS generated model loop.
    LensCatalog withStars() {
        if (items.containsKey("constellation_lens") || items.containsKey("blank_resonance_lens"))
            throw new IllegalArgumentException("Reserved resonance lens id");
        return new LensCatalog(items, LensStar.ALL.stream().map(LensStar::lens).toList());
    }
    private LensCatalog(Map<String,Lens> all, List<Lens> variants) {
        Map<String,Lens> byAttribute = new LinkedHashMap<>();
        Set<Integer> used = new HashSet<>();
        var definitions = new ArrayList<>(all.values());
        definitions.addAll(variants);
        for (Lens lens : definitions) {
            if (byAttribute.putIfAbsent(lens.attribute(), lens) != null || !used.add(lens.frequency()))
                throw new IllegalArgumentException("Duplicate optical attribute or channel: " + lens.attribute());
        }
        this.items = Collections.unmodifiableMap(new LinkedHashMap<>(all));
        this.attributes = Map.copyOf(byAttribute);
    }

    public Collection<Lens> lenses() { return items.values(); }
    public Lens forAttribute(String attribute) { return attributes.get(attribute); }

    static LensCatalog load(List<Path> folders, List<JsonObject> scripts) {
        Map<String,Lens> result = new LinkedHashMap<>();
        for (Path folder : folders) {
            if (!Files.isDirectory(folder)) continue;
            var seen = new HashSet<String>();
            try (var files = Files.list(folder)) {
                for (Path path : files.filter(p -> p.getFileName().toString().endsWith(".json")).sorted().toList()) {
                    try {
                        Lens lens = parse(JsonParser.parseString(Files.readString(path)).getAsJsonObject());
                        if (!seen.add(lens.id())) throw new IllegalArgumentException("Duplicate lens " + lens.id());
                        result.put(lens.id(),lens);
                    } catch (RuntimeException err) {
                        throw new IllegalArgumentException("Invalid optical lens " + path,err);
                    }
                }
            } catch(IOException ex) { throw new UncheckedIOException(ex); }
        }
        for(JsonObject json : scripts) {
            Lens lens = parse(json);
            result.put(lens.id(),lens);
        }
        return new LensCatalog(result);
    }

    static Lens parse(JsonObject obj) {
        String id = string(obj,"id").replaceFirst("^eotp_core:","");
        if(!id.matches("[a-z][a-z0-9_]{0,60}_lens")) throw new IllegalArgumentException("Expected <name>_lens");
        String attr = string(obj,"attribute");
        if(attr.length() > 96 || attr.indexOf(':') < 1 || attr.endsWith(":") || ResourceLocation.tryParse(attr) == null)
            throw new IllegalArgumentException("Expected a namespaced optical attribute");
        int tint = rgb(string(obj,"color"));
        var bands = new ArrayList<Integer>();
        if(obj.has("bands")) for(var value : obj.getAsJsonArray("bands")) bands.add(rgb(value.getAsString()));
        if(bands.isEmpty()) bands.add(tint);
        if (URANIUM.equals(attr)) {
            if (bands.size()!=2 || bands.get(0).equals(bands.get(1))) throw new IllegalArgumentException("Uranium alloy requires two distinct colors");
        } else if((bands.size()!=1 && bands.size()!=3) || (TRICOLOR.equals(attr) && new HashSet<>(bands).size()!=3))
            throw new IllegalArgumentException("Use one color or three distinct colors for the hymn");
        String texture = obj.has("texture") ? string(obj,"texture") : "eotp_core:item/"+id;
        if (ResourceLocation.tryParse(texture)==null || texture.contains(".."))
            throw new IllegalArgumentException("Invalid lens texture");
        return new Lens(id,attr,tint,bands,string(obj,"zh"),string(obj,"en"),texture);
    }
    private static int rgb(String value) {
        if(!value.matches("#[a-fA-F0-9]{6}")) throw new IllegalArgumentException("Expected #RRGGBB, got " + value);
        return Integer.parseInt(value.substring(1),16);
    }
    private static String string(JsonObject obj, String key) {
        if (!obj.has(key) || !obj.get(key).isJsonPrimitive() || obj.get(key).getAsString().isBlank())
            throw new IllegalArgumentException("Missing optical lens property " + key);
        return obj.get(key).getAsString();
    }
}
