package dev.eotp.core.integration.revelation;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

final class RevelationStructure {
    static final int TIERS = 4;
    static final int RAY_TICKS = RitualLogic.WINDUP;
    record Part(BlockPos offset, BlockState state, int tier, boolean cap) {}
    record Form(int tier, Rotation rotation) {}
    private record Row(int x, int y, int z, String block, Map<String,String> properties, int tier, boolean cap) {}
    private static final List<List<Part>> TEMPLATES = load();

    private static List<List<Part>> load() {
        var stream = RevelationStructure.class.getResourceAsStream("/data/eotp_core/revelation_structure/altar.json");
        try (var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            var rows = new Gson().fromJson(reader, Row[].class);
            var templates = new ArrayList<List<Part>>();
            for (var rotation : Rotation.values()) {
                var parts = new ArrayList<Part>();
                for (var row : rows) {
                    var block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(row.block)).orElseThrow();
                    var state = block.defaultBlockState();
                    for (var property : row.properties.entrySet()) {
                        var key = block.getStateDefinition().getProperty(property.getKey());
                        state = apply(state, Objects.requireNonNull(key), property.getValue());
                    }
                    var offset = new BlockPos(row.x, row.y, row.z).rotate(rotation);
                    parts.add(new Part(offset, state.rotate(rotation), row.tier, row.cap));
                }
                templates.add(List.copyOf(parts));
            }
            return List.copyOf(templates);
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Cannot read revelation altar structure", ex);
        }
    }
    private static <T extends Comparable<T>> BlockState apply(BlockState state, Property<T> key, String value) {
        return state.setValue(key, key.getValue(value).orElseThrow());
    }
    static List<Part> parts(Rotation rotation) { return TEMPLATES.get(rotation.ordinal()); }

    static Form match(Level level, BlockPos origin) {
        Form best = new Form(0, Rotation.NONE);
        for (var rotation : Rotation.values()) {
            int completed = formedTier(level, origin, rotation);
            if (completed > best.tier) best = new Form(completed, rotation);
            if (completed == TIERS) break;
        }
        return best;
    }

    static int formedTier(Level level, BlockPos origin, Rotation rotation) {
        for (var part : parts(rotation)) {
            if (!matches(level, origin, part)) return Math.max(0, part.tier() - 1);
        }
        return TIERS;
    }

    private static boolean matches(Level level, BlockPos origin, Part part) {
        var pos = origin.offset(part.offset);
        return level.isLoaded(pos) && level.getBlockState(pos) == part.state;
    }
}
