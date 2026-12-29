package dev.eotp.core.compat.grape;

import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import dev.eotp.core.processing.scripted.ProcessingRegistry;

public final class GrapeVarieties {
    public static final String TAVERN = "kaleidoscope_tavern";
    private static final Map<ResourceLocation, Variety> VARIETIES = new LinkedHashMap<>();
    public record Soil(ResourceLocation id, boolean tag) {
        public boolean matches(BlockState state) {
            return tag ? state.is(TagKey.create(Registries.BLOCK, id))
                : BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(id);
        }
        public List<Block> blocks() {
            if (!tag) return BuiltInRegistries.BLOCK.getOptional(id).stream().toList();
            return BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK, id)).stream()
                .flatMap(set -> set.stream()).map(holder -> holder.value()).toList();
        }
    }
    public record Variety(ResourceLocation id, Soil soil, float chance, ResourceLocation harvest,
                          ResourceLocation fruitTexture, ResourceLocation vineTexture) {
        public ResourceLocation crop() { return id.withSuffix("_crop"); }
        public ResourceLocation trellis() { return id.withSuffix("_trellis"); }
    }
    public static Collection<Variety> all() { return Collections.unmodifiableCollection(VARIETIES.values()); }
    public static void define(String name, String substrate, double chance, String harvest, String fruitTexture, String vineTexture) {
        if (ProcessingRegistry.frozen()) throw new IllegalStateException("Grape varieties must be defined at startup");
        if (!Double.isFinite(chance) || chance < 0 || chance > 1) throw new IllegalArgumentException("Growth probability must be between 0 and 1");
        var id = ResourceLocation.parse(name);
        boolean tag = substrate.startsWith("#");
        var soil = new Soil(ResourceLocation.parse(tag ? substrate.substring(1) : substrate), tag);
        var fruit = ResourceLocation.parse(harvest);
        if (fruit.equals(ResourceLocation.withDefaultNamespace("air"))) throw new IllegalArgumentException("Empty grape harvest for " + id);
        var entry = new Variety(id, soil, (float) chance, fruit, ResourceLocation.parse(fruitTexture), ResourceLocation.parse(vineTexture));
        if (VARIETIES.putIfAbsent(id, entry) != null) throw new IllegalArgumentException("Duplicate grape variety: " + id);
    }
    private GrapeVarieties() {}
}
