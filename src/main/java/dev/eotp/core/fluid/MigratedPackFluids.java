package dev.eotp.core.fluid;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.eotp.core.EOTPCore;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.Objects;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Save aliases for the fluid registrations owned by KubeJS. */
public final class MigratedPackFluids {
    private static final Set<ResourceLocation> PACK_FLUIDS = new HashSet<>();

    private static JsonElement read(String file) {
        try (var reader = new InputStreamReader(Objects.requireNonNull(
                MigratedPackFluids.class.getResourceAsStream("/" + file)), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader);
        } catch (java.io.IOException ex) { throw new java.io.UncheckedIOException(ex); }
    }
    private static final Set<ResourceLocation> AUTHORED_SPRITES = Set.of(
            ResourceLocation.parse("kubejs:material_hymn"), ResourceLocation.parse("kubejs:spirit_hymn"),
            ResourceLocation.parse("kubejs:soul_hymn"),
            ResourceLocation.parse("kubejs:mixed_fruit_juice"),
            ResourceLocation.parse("kubejs:colanium"),
            ResourceLocation.parse("kubejs:spritenium"),
            ResourceLocation.parse("kubejs:fantanium"),
            ResourceLocation.parse("kubejs:ramunium"),
            ResourceLocation.parse("kubejs:creamium"),
            ResourceLocation.parse("kubejs:jianlium"),
            ResourceLocation.parse("kubejs:borealium"),
            ResourceLocation.parse("kubejs:dewnium"),
            ResourceLocation.parse("kubejs:kvassium"));

    public static boolean usesPackTexture(ResourceLocation id) {
        return PACK_FLUIDS.contains(id) || AUTHORED_SPRITES.contains(id);
    }

    public static void registerAliases(IEventBus bus) {
        DeferredRegister<Fluid> fluids = DeferredRegister.create(Registries.FLUID, EOTPCore.MOD_ID);
        DeferredRegister<FluidType> types = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, EOTPCore.MOD_ID);
        for (var node : read("eotp_fluids.json").getAsJsonArray()) {
            var def = node.getAsJsonObject();
            boolean metal = def.get("kind").getAsString().equals("metal");
            add(fluids, types, def.get("id").getAsString(), metal);
        }
        for (var node : read("eotp_taiga.json").getAsJsonObject().getAsJsonArray("fluids")) {
            String name = node.getAsJsonObject().get("id").getAsString();
            add(fluids, types, "taiga_molten_" + name, true);
        }
        fluids.register(bus);
        types.register(bus);
    }
    private static void add(DeferredRegister<Fluid> fluids, DeferredRegister<FluidType> types,
                                        String name, boolean metal) {
        var target = ResourceLocation.fromNamespaceAndPath("kubejs", name);
        PACK_FLUIDS.add(target);
        var old = EOTPCore.id(name);
        fluids.addAlias(old, target);
        fluids.addAlias(old.withPrefix("flowing_"), target.withPrefix("flowing_"));
        types.addAlias(old, target);
        EOTPCore.BLOCKS.addAlias(old, target);
        if (metal) EOTPCore.ITEMS.addAlias(old.withSuffix("_bucket"), target.withSuffix("_bucket"));
    }
}
