package dev.eotp.core.fusion;

import net.minecraft.network.chat.Component;
import com.google.gson.JsonObject;
import dev.eotp.core.EOTPCore;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

/** Startup only. KubeJS is optional, so no script classes appear in this file. */
public final class FusionTypes {
    private FusionTypes() {}
    private static final List<JsonObject> scripts = new ArrayList<>();
    private static volatile FusionCatalog catalog;

    public static synchronized void define(JsonObject definition) {
        if (catalog != null) throw new IllegalStateException("Fusion injector registration is closed. Restart the game.");
        FusionCatalog.parse(definition);
        scripts.add(definition.deepCopy());
    }

    static synchronized FusionCatalog freeze() {
        var file = ModList.get().getModFileById(EOTPCore.MOD_ID).getFile();
        String dir = FusionCatalog.DIRECTORY;
        return freeze(file.findResource("data", EOTPCore.MOD_ID, dir),
                FMLPaths.CONFIGDIR.get().resolve(EOTPCore.MOD_ID).resolve(dir),
                FMLPaths.GAMEDIR.get().resolve("kubejs/data").resolve(EOTPCore.MOD_ID).resolve(dir));
    }
    static synchronized FusionCatalog freeze(Path builtin, Path config, Path kubeData) {
        if (catalog != null) throw new IllegalStateException("Fusion injectors are already registered");
        var definitions = FusionCatalog.load(builtin, config, kubeData, scripts);
        catalog = definitions;
        scripts.clear();
        return definitions;
    }

    static List<DeferredBlock<FusionMachines.Emitter>> registerBlocks(FusionCatalog catalog,
            DeferredRegister.Blocks blocks, DeferredRegister.Items items, Supplier<BlockBehaviour.Properties> props) {
        var registered = new ArrayList<DeferredBlock<FusionMachines.Emitter>>();
        for (var def : catalog.definitions().values()) {
            var block = blocks.register(def.path(), () -> new FusionMachines.Emitter(props.get(), def.id()));
            items.registerSimpleBlockItem(block);
            registered.add(block);
        }
        return List.copyOf(registered);
    }

    static FusionCatalog catalog() {
        return Objects.requireNonNull(catalog, "Fusion injector definitions are not ready until NewRegistryEvent");
    }
    static FusionCatalog.Definition require(ResourceLocation type) {
        var def = catalog().definitions().get(type);
        if (def == null) throw new IllegalArgumentException("Unknown fusion injector type " + type);
        return def;
    }

    /** Every registered injector, including a type with no additional compatible recipes. */
    static Component supportedTypes(ResourceLocation installed) {
        var label = Component.empty();
        for (var id : require(installed).supports()) {
            if (!label.getSiblings().isEmpty()) label.append(Component.translatable("tooltip.eotp_core.injector_separator"));
            label.append(Component.translatable(id.toLanguageKey("fusion_type")).withColor(require(id).tint()));
        }
        return Component.translatable("tooltip.eotp_core.injector_types", label).withColor(0xaaaaaa);
    }
    static boolean known(ResourceLocation type) {
        return catalog().definitions().containsKey(type);
    }
    static boolean supports(ResourceLocation installed, ResourceLocation required) {
        if (installed.equals(required)) return true;
        var def = catalog().definitions().get(installed);
        return def != null && def.accepts(required);
    }

    /** Use either the short key or the full type id in EOTPRecipes.fusion. */
    public static JsonObject normalizeRecipe(JsonObject source) {
        var copy = source.deepCopy();
        if (!copy.has("injectors") || !copy.get("injectors").isJsonArray())
            throw new IllegalArgumentException("Fusion recipe requires an injectors array");
        for (var entry : copy.getAsJsonArray("injectors")) {
            var port = entry.getAsJsonObject();
            if (!port.has("injector")) throw new IllegalArgumentException("Missing fusion port injector");
            var type = FusionCatalog.typeId(port.get("injector").getAsString());
            require(type);
            port.addProperty("injector", type.toString());
        }
        return copy;
    }
}

