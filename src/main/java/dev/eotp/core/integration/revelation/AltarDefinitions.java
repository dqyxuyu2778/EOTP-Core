package dev.eotp.core.integration.revelation;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.eotp.core.EOTPCore;
import dev.latvian.mods.kubejs.recipe.RecipesKubeEvent;
import java.io.IOException;
import java.io.Reader;

/** Keep the author's existing data path. Convert only at datapack reload, never on click or on a JEI client. */
public final class AltarDefinitions {
    private AltarDefinitions() {}
    public static final class Definition {
        public final String id;
        public final JsonObject data;
        private Definition(String id, JsonObject data){ this.id = id; this.data = data; }
    }

    public static Definition revelation(RecipesKubeEvent event, String sigil) {
        var path = EOTPCore.id("revelation_ritual/" + sigil + ".json");
        try (var reader = event.resourceManager.openAsReader(path)) {
            return convert(reader, sigil);
        } catch (IOException | RuntimeException failure) {
            throw new IllegalArgumentException("Cannot import altar definition " + path, failure);
        }
    }

    static Definition convert(Reader reader, String sigil) {
        JsonObject source = JsonParser.parseReader(reader).getAsJsonObject();
        if (RitualLogic.cinematic(sigil) < 0) throw new IllegalArgumentException("Unknown revelation " + sigil);
        JsonObject data = new JsonObject();
        data.addProperty("type", "eotp_core:altar");
        data.addProperty("min_tier", source.get("min_tier").getAsInt());
        data.addProperty("center", source.getAsJsonObject("center").get("item").getAsString());
        JsonArray offerings = new JsonArray();
        for (var entry : source.getAsJsonArray("unordered_offerings"))
            offerings.add(entry.getAsJsonObject().get("item").getAsString());
        data.add("offerings", offerings);
        data.addProperty("result", source.get("advancement").getAsString());
        data.addProperty("action", "reveal");
        data.addProperty("sigil", sigil);
        return new Definition(source.get("id").getAsString(), data);
    }
}
