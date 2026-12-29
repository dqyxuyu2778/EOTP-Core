package dev.eotp.core.compat.kubejs;
import dev.eotp.core.processing.scripted.*;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.event.*;
import dev.latvian.mods.kubejs.script.*;
import dev.latvian.mods.kubejs.recipe.*;
import dev.latvian.mods.rhino.Context;
import com.google.gson.JsonObject;

public final class ProcessingPlugin implements KubeJSPlugin {
    private static volatile java.util.function.UnaryOperator<JsonObject> assembly;

    public static void bindAssembly(java.util.function.UnaryOperator<JsonObject> builder) {
        assembly = java.util.Objects.requireNonNull(builder);
    }

    public static final EventGroup GROUP = EventGroup.of("eotpProcessing");
    public static final EventHandler REGISTER = GROUP.startup("register", () -> Registration.class);
    @Override public void registerBuilderTypes(dev.latvian.mods.kubejs.registry.BuilderTypeRegistry registry) {
        dev.eotp.core.integration.revelation.RitualAltarBlock.register(registry);
    }
    @Override public void registerEvents(EventGroupRegistry registry) { registry.register(GROUP); }
    @Override public void registerBindings(BindingRegistry bindings) {
        bindings.add("EOTPProcessingEvents", new EventGroupWrapper(bindings.type(), GROUP));
        bindings.add("EOTPRecipes", new Recipes());
        bindings.add("EOTPSpecialSources", new SourceBindings());
    }
    @Override public void afterScriptsLoaded(ScriptManager manager) {
        if (manager.scriptType == ScriptType.STARTUP && !ProcessingRegistry.frozen()) REGISTER.post(ScriptType.STARTUP, new Registration());
    }
    @Override public void generateLang(dev.latvian.mods.kubejs.client.LangKubeEvent event) {
        if (!"zh_cn".equals(event.lang()) && !"en_us".equals(event.lang())) return;
        for (var lens : dev.eotp.core.optical.LensTypes.all()) {
            var name = "zh_cn".equals(event.lang()) ? lens.zh() : lens.en();
            event.add("eotp_core","item.eotp_core." + lens.id(),name);
            if (!dev.eotp.core.optical.LensCatalog.ARCANA.equals(lens.attribute())
                    && !dev.eotp.core.optical.LensCatalog.TRICOLOR.equals(lens.attribute())
                    && !dev.eotp.core.optical.LensCatalog.URANIUM.equals(lens.attribute()))
                event.add("eotp_core","beam_attribute." + lens.attribute().replace(':','.'),name);
        }
    }
    @Override public void generateAssets(dev.latvian.mods.kubejs.generator.KubeAssetGenerator pack) {
        dev.eotp.core.compat.grape.GrapeResources.assets(pack);
        for (var lens : dev.eotp.core.optical.LensTypes.all()) {
            pack.json(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("eotp_core","models/item/" + lens.id()),
                    new com.google.gson.Gson().toJsonTree(java.util.Map.of("parent","minecraft:item/generated","textures",java.util.Map.of("layer0",lens.texture()))));
        }
    }
    @Override public void generateData(dev.latvian.mods.kubejs.generator.KubeDataGenerator pack) {
        dev.eotp.core.compat.grape.GrapeResources.data(pack);
    }
    public static final class Registration implements KubeEvent {
        public void grape(String id, String substrate, double chance, String harvest, String fruitTexture, String vineTexture) {
            if (net.neoforged.fml.ModList.get().isLoaded("kaleidoscope_tavern"))
                dev.eotp.core.compat.grape.GrapeVarieties.define(id, substrate, chance, harvest, fruitTexture, vineTexture);
        }
        public void specialSource(JsonObject definition) {
            dev.eotp.core.compat.aurora.SpecialSources.register(definition);
        }
        public void opticalLens(JsonObject definition) {
            if (net.neoforged.fml.ModList.get().isLoaded("create_optical"))
                dev.eotp.core.optical.LensTypes.define(definition);
        }
        public void fusionInjector(JsonObject definition) {
            dev.eotp.core.fusion.FusionTypes.define(definition);
        }
        public void crystal(JsonObject definition) {
            dev.eotp.core.integration.crystals.CrystalTypes.defineCrystal(definition);
        }
        public void crystalCluster(JsonObject definition) {
            dev.eotp.core.integration.crystals.CrystalTypes.defineCluster(definition);
        }
        public void crystalMother(JsonObject definition) {
            dev.eotp.core.integration.crystals.CrystalTypes.defineMother(definition);
        }
        public FanDefinition fan(String id) { return new FanDefinition(id); }
        public GooDefinition goo(String id) { return new GooDefinition(id); }
        public ClusterDefinition rawOreCluster(String id, String resource, int jeiCount) { return new ClusterDefinition(id, resource, jeiCount); }
    }
    public static final class Recipes {
        public KubeRecipe fusion(Context cx, RecipesKubeEvent event, JsonObject definition) {
            var recipe = dev.eotp.core.fusion.FusionTypes.normalizeRecipe(definition);
            recipe.addProperty("type", "eotp_core:fusion");
            return event.custom(cx, recipe);
        }
        public KubeRecipe knightmetalAssembly(Context cx, RecipesKubeEvent event, JsonObject definition) {
            var builder = assembly;
            if (builder == null) throw new IllegalStateException("Knightmetal assembly integration not installed");
            return event.custom(cx, builder.apply(definition));
        }
        public KubeRecipe crystalInfusion(Context cx, RecipesKubeEvent event, JsonObject definition) {
            var recipe = definition.deepCopy();
            recipe.addProperty("type", "eotp_core:crystal_infusion");
            return event.custom(cx, recipe);
        }
        public KubeRecipe primitiveExtracting(Context cx, RecipesKubeEvent event, JsonObject definition) {
            var recipe = definition.deepCopy();
            recipe.addProperty("type", "eotp_core:primitive_extracting");
            return event.custom(cx, recipe);
        }
        public KubeRecipe fan(Context cx, RecipesKubeEvent event, String type, JsonObject json) {
            if (ProcessingRegistry.fans().stream().noneMatch(d -> d.id.toString().equals(type))) throw new IllegalArgumentException("Unknown scripted fan: " + type);
            var recipe = json.deepCopy(); recipe.addProperty("type", type); return event.custom(cx, recipe);
        }
        public KubeRecipe goo(Context cx, RecipesKubeEvent event, String type, JsonObject json) {
            if (ProcessingRegistry.goos().stream().noneMatch(d -> d.id.toString().equals(type))) throw new IllegalArgumentException("Unknown scripted goo: " + type);
            var recipe = json.deepCopy(); recipe.addProperty("type", type); return event.custom(cx, recipe);
        }
    }
}
