package dev.eotp.core.compat.aurora;

import com.google.gson.JsonObject;
import java.util.*;
import net.minecraft.resources.ResourceLocation;

/** Public startup declaration. Colors are RGB; asset names are atlas IDs without textures/ or .png. */
public record SourceDefinition(ResourceLocation id, String zh, String en, int color, int highlight,
                               Trail trail, ResourceLocation texture, ResourceLocation icon) {
    public enum Trail { HELIX, PULSE, SPARK }
    private static final Set<String> FIELDS = Set.of("id","zh","en","color","highlight","trail","texture","icon");

    public SourceDefinition {
        Objects.requireNonNull(id, "source id");
        Objects.requireNonNull(trail, "trail");
        if (!id.getNamespace().matches("[a-z0-9][a-z0-9_.-]*") ||
            !id.getPath().matches("[a-z0-9_][a-z0-9_.-]*(/[a-z0-9_][a-z0-9_.-]*)*") ||
            id.toString().contains("..") || id.getNamespace().equals("minecraft") ||
            id.toString().equals("ars_nouveau:source") || id.toString().equals("arseng:source"))
            throw new IllegalArgumentException("Invalid or reserved special source: " + id);
        if (zh == null || zh.isBlank() || en == null || en.isBlank())
            throw new IllegalArgumentException("Both zh and en must be nonempty: " + id);
        if (((color | highlight) & 0xff000000) != 0) throw new IllegalArgumentException("Expected RGB colors for " + id);
    }

    public SourceDefinition(ResourceLocation id, String zh, String en, int color, int highlight, Trail trail) {
        this(id, zh, en, color, highlight, trail, null, null);
    }

    public static SourceDefinition parse(JsonObject o) {
        for (var key : o.keySet()) if (!FIELDS.contains(key))
            throw new IllegalArgumentException("Unknown special source field: " + key);
        String name = text(o,"id");
        if (!name.contains(":")) name = "eotp_core:" + name;
        int color = rgb(text(o,"color"));
        int highlight = o.has("highlight") ? rgb(text(o,"highlight")) : 0xffffff;
        return new SourceDefinition(ResourceLocation.parse(name), text(o,"zh"), text(o,"en"), color, highlight,
                Trail.valueOf(text(o,"trail").toUpperCase(Locale.ROOT)), asset(o,"texture"), asset(o,"icon"));
    }
    private static String text(JsonObject o, String key) {
        if (!o.has(key) || !o.get(key).isJsonPrimitive() || !o.getAsJsonPrimitive(key).isString())
            throw new IllegalArgumentException("Missing or non-string special source field: " + key);
        return o.get(key).getAsString().trim();
    }
    private static int rgb(String value) {
        if (!value.matches("#?[a-fA-F0-9]{6}")) throw new IllegalArgumentException("Expected #RRGGBB: " + value);
        return Integer.parseInt(value.replace("#",""),16);
    }
    private static ResourceLocation asset(JsonObject o, String key) {
        if (!o.has(key)) return null;
        String value = text(o,key);
        if (!value.contains(":") || value.contains("..") || value.endsWith(".png") || value.contains(":textures/"))
            throw new IllegalArgumentException("Expected namespace:block/name or namespace:item/name for " + key);
        return ResourceLocation.parse(value);
    }
}
