package dev.eotp.core.fusion;

import com.google.gson.Gson;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.resource.EmptyPackResources;

/** Native, low-priority resources. Higher-priority packs can replace individual models and names. */
final class FusionPack extends EmptyPackResources {
    private static final Gson JSON = new Gson();
    private final PackType domain;
    private final Map<ResourceLocation,byte[]> files = new LinkedHashMap<>();
    private final Set<String> namespaces;

    static void add(AddPackFindersEvent event) {
        var domain = event.getPackType();
        var title = Component.literal("EOTP Fusion Injectors");
        var info = new PackLocationInfo("eotp_fusion_injectors", title, PackSource.BUILT_IN, Optional.empty());
        var meta = new PackMetadataSection(title, SharedConstants.getCurrentVersion().getPackVersion(domain));
        var supplier = new EmptyResourcesSupplier(meta) {
            private FusionPack cache;
            @Override public synchronized PackResources openFull(PackLocationInfo location, Pack.Metadata data) {
                if (cache == null) cache = new FusionPack(location, meta, domain, FusionTypes.catalog());
                return cache;
            }
        };
        event.addRepositorySource(out -> out.accept(Objects.requireNonNull(Pack.readMetaAndCreate(
                info, supplier, domain, new PackSelectionConfig(true, Pack.Position.BOTTOM, true)))));
    }

    FusionPack(PackLocationInfo info, PackMetadataSection meta, PackType type, FusionCatalog catalog) {
        super(info, meta);
        domain = type;
        if (type == PackType.CLIENT_RESOURCES) client(catalog);
        else server(catalog);
        namespaces = type == PackType.CLIENT_RESOURCES ? Set.of("eotp_core") : Set.of("eotp_core", "minecraft");
    }

    private void put(String path, Object value) {
        var key = ResourceLocation.parse((path.contains(":") ? path : "eotp_core:" + path) + ".json");
        files.put(key, JSON.toJson(value).getBytes(StandardCharsets.UTF_8));
    }
    private void client(FusionCatalog catalog) {
        var en = new LinkedHashMap<String,String>();
        var zh = new LinkedHashMap<String,String>();
        for (var type : catalog.definitions().values()) {
            String model = type.model().toString();
            if (type.texture() != null) {
                put("models/" + type.model().getPath(), Map.of("parent", "eotp_core:block/queen_injector",
                        "textures", Map.of("sheet", type.texture().toString(), "particle", type.particle().toString())));
            }
            put("blockstates/" + type.path(), Map.of("variants", Map.of(
                    "facing=up", Map.of("model", model),
                    "facing=down", Map.of("model", model, "x", 180),
                    "facing=north", Map.of("model", model, "x", 90),
                    "facing=east", Map.of("model", model, "x", 90, "y", 90),
                    "facing=south", Map.of("model", model, "x", 90, "y", 180),
                    "facing=west", Map.of("model", model, "x", 90, "y", 270))));
            put("models/item/" + type.path(), Map.of("parent", model));
            en.put(type.id().toLanguageKey("fusion_type"), type.en());
            zh.put(type.id().toLanguageKey("fusion_type"), type.zh());
            en.put(type.block().toLanguageKey("block"), type.en() + " Fusion Injector");
            zh.put(type.block().toLanguageKey("block"), type.zh() + "注入器");
        }
        put("lang/en_us", en);
        put("lang/zh_cn", zh);
    }
    private void server(FusionCatalog catalog) {
        var entries = new ArrayList<String>();
        for (var type : catalog.definitions().values()) {
            String id = type.block().toString();
            entries.add(id);
            put("loot_table/blocks/" + type.path(), Map.of("type", "minecraft:block", "pools", List.of(Map.of(
                    "rolls", 1, "entries", List.of(Map.of("name", id, "type", "minecraft:item")),
                    "conditions", List.of(Map.of("condition", "minecraft:survives_explosion"))))));
        }
        var tag = Map.of("values", entries);
        put("minecraft:tags/block/mineable/pickaxe", tag);
        put("minecraft:tags/block/needs_iron_tool", tag);
        put("tags/block/fusion_injectors", tag);
        put("tags/item/fusion_injectors", tag);
    }

    @Override public Set<String> getNamespaces(PackType type) {
        return type == domain ? namespaces : Set.of();
    }
    @Override public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
        byte[] data = type == domain ? files.get(id) : null;
        return data == null ? null : () -> new ByteArrayInputStream(data);
    }
    @Override public void listResources(PackType type, String ns, String path, ResourceOutput out) {
        if (type != domain) return;
        String prefix = path.isEmpty() ? "" : path + "/";
        files.forEach((id, bytes) -> {
            if (ns.equals(id.getNamespace()) && id.getPath().startsWith(prefix))
                out.accept(id, () -> new ByteArrayInputStream(bytes));
        });
    }
}
