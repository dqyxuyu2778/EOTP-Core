package dev.eotp.core.integration.voidschool;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import dev.eotp.core.EOTPCore;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.phys.Vec3;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

record FuriosoTrack(List<Vec3> root, List<Vec3> target, List<Hit> hits) {
    record Hit(double frame, int stage, String kind) {}

    private static ResourceManager resourceOwner;
    private static FuriosoTrack cached;

    static FuriosoTrack load(ServerLevel level) {
        var resources = level.getServer().getResourceManager();
        if (resourceOwner == resources && cached != null) return cached;
        var file = EOTPCore.id("furioso/performance.json");
        try (var reader = resources.getResourceOrThrow(file).openAsReader()) {
            var json = JsonParser.parseReader(reader).getAsJsonObject();
            var root = positions(json.getAsJsonArray("root"));
            var target = positions(json.getAsJsonArray("target"));
            List<Hit> hits = new ArrayList<>();
            for (var entry : json.getAsJsonArray("events")) {
                var event = entry.getAsJsonObject();
                hits.add(new Hit(event.get("frame").getAsDouble(), event.get("stage").getAsInt(), event.get("kind").getAsString()));
            }
            if (json.get("fps").getAsInt() != 60 || root.size()!=FuriosoStages.FRAMES || root.size()!=target.size() || hits.isEmpty())
                throw new IllegalArgumentException("Unexpected Furioso performance format in " + file);
            cached = new FuriosoTrack(root, target, List.copyOf(hits));
            resourceOwner = resources;
            return cached;
        } catch (IOException error) {
            throw new UncheckedIOException("Loading "+file, error);
        }
    }

    private static List<Vec3> positions(JsonArray array) {
        List<Vec3> result = new ArrayList<>(array.size());
        for (var entry : array) {
            var v=entry.getAsJsonArray();
            result.add(new Vec3(v.get(0).getAsDouble(),v.get(1).getAsDouble(),v.get(2).getAsDouble()));
        }
        return List.copyOf(result);
    }
}
