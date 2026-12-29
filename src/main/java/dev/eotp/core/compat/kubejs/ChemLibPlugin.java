package dev.eotp.core.compat.kubejs;

import dev.eotp.core.compat.chemlib.ElementCatalog;
import dev.latvian.mods.kubejs.event.*;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.*;
import net.neoforged.fml.ModList;

public final class ChemLibPlugin implements KubeJSPlugin {
    private static final EventGroup GROUP = EventGroup.of("chemLib");
    private static final EventHandler ELEMENTS = GROUP.startup("elements", () -> Registration.class);

    @Override public void registerEvents(EventGroupRegistry registry) { registry.register(GROUP); }

    @Override public void registerBindings(BindingRegistry bindings) {
        if (bindings.type() == ScriptType.STARTUP)
            bindings.add("ChemLibEvents", new EventGroupWrapper(bindings.type(), GROUP));
        bindings.add("ChemLibMetals", new ElementCatalog.Links(ElementCatalog.INSTANCE));
    }

    @Override public void afterScriptsLoaded(ScriptManager manager) {
        if (manager.scriptType == ScriptType.STARTUP && ModList.get().isLoaded("chemlib") && !ElementCatalog.INSTANCE.frozen())
            ELEMENTS.post(ScriptType.STARTUP, new Registration());
    }

    public static final class Registration implements KubeEvent {
        public ElementCatalog.Builder create(String id) { return ElementCatalog.INSTANCE.create(id); }
    }

    @Override public void generateAssets(KubeAssetGenerator pack) {
        for (var d : ElementCatalog.INSTANCE.definitions()) {
            pack.json(d.id().withPrefix("models/item/"), d.itemModel());
            if (d.texture() != null) pack.json(d.model().withPrefix("models/"), d.sampleModel());
        }
    }
}
