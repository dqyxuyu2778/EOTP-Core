package dev.eotp.core.compat.grape;

import com.google.gson.*;
import dev.latvian.mods.kubejs.generator.KubeResourceGenerator;
import java.io.*;
import java.nio.file.Files;
import java.util.HashSet;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

public final class GrapeResources {
    private static JsonObject template(String root, String path) {
        var file = ModList.get().getModFileById(GrapeVarieties.TAVERN).getFile()
            .findResource(root, GrapeVarieties.TAVERN, path + ".json");
        try (var reader = Files.newBufferedReader(file)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) { throw new UncheckedIOException("Cannot read Tavern template " + path, e); }
    }
    public static void assets(KubeResourceGenerator pack) {
        for (var v : GrapeVarieties.all()) {
            blockModels(pack, "grape_crop", v.crop(), v.fruitTexture());
            blockModels(pack, "grapevine_trellis", v.trellis(), v.vineTexture());
        }
    }
    private static void blockModels(KubeResourceGenerator pack, String original, ResourceLocation block, ResourceLocation texture) {
        var state = template("assets", "blockstates/" + original);
        var emitted = new HashSet<ResourceLocation>();
        for (var variant : state.getAsJsonObject("variants").asMap().values()) {
            var spec = variant.getAsJsonObject();
            var parent = ResourceLocation.parse(spec.get("model").getAsString());
            var model = block.withPath("block/" + block.getPath() + "/" + parent.getPath().substring(parent.getPath().lastIndexOf('/') + 1));
            spec.addProperty("model", model.toString());
            if (!emitted.add(model)) continue;
            var child = new JsonObject();
            child.addProperty("parent", parent.toString());
            child.addProperty("render_type", "minecraft:cutout");
            var textures = new JsonObject();
            textures.addProperty("0", texture.toString());
            child.add("textures", textures);
            pack.json(model.withPrefix("models/"), child);
        }
        pack.json(block.withPrefix("blockstates/"), state);
    }
    public static void data(KubeResourceGenerator pack) {
        if (GrapeVarieties.all().isEmpty()) return;
        var vines = new JsonArray();
        for (var v : GrapeVarieties.all()) {
            vines.add(v.trellis().toString());
            var crop = template("data", "loot_table/blocks/grape_crop");
            crop.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0)
                .getAsJsonObject().addProperty("name", v.harvest().toString());
            loot(pack, v.crop(), crop);
            loot(pack, v.trellis(), template("data", "loot_table/blocks/grapevine_trellis"));
        }
        var tag = new JsonObject();
        tag.addProperty("replace", false);
        tag.add("values", vines);
        pack.json(ResourceLocation.fromNamespaceAndPath(GrapeVarieties.TAVERN, "tags/block/grapevine_trellises"), tag);
    }
    private static void loot(KubeResourceGenerator pack, ResourceLocation id, JsonObject loot) {
        loot.addProperty("random_sequence", id.withPrefix("blocks/").toString());
        pack.json(id.withPrefix("loot_table/blocks/"), loot);
    }
    private GrapeResources() {}
}
