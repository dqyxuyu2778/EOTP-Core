package dev.eotp.core.optical;

import com.google.gson.JsonObject;
import dev.eotp.core.EOTPCore;
import java.util.*;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

/** No references to optional optical classes in the KubeJS startup path. */
public final class LensTypes {
    private static final List<JsonObject> SCRIPTS = new ArrayList<>();
    private static volatile LensCatalog catalog;
    private LensTypes() {}

    public static synchronized void define(JsonObject definition) {
        if (catalog != null) throw new IllegalStateException("Optical lens registration is closed. Restart required.");
        LensCatalog.parse(definition);
        SCRIPTS.add(definition.deepCopy());
    }
    static synchronized LensCatalog freeze() {
        if (catalog != null) return catalog;
        var file = ModList.get().getModFileById(EOTPCore.MOD_ID).getFile();
        String dir = LensCatalog.DIRECTORY;
        var loaded = LensCatalog.load(List.of(
                file.findResource("data", EOTPCore.MOD_ID, dir),
                FMLPaths.CONFIGDIR.get().resolve(EOTPCore.MOD_ID).resolve(dir),
                FMLPaths.GAMEDIR.get().resolve("kubejs/data").resolve(EOTPCore.MOD_ID).resolve(dir)),SCRIPTS);
        catalog = ModList.get().isLoaded("astralsorcery") ? loaded.withStars() : loaded;
        SCRIPTS.clear();
        return catalog;
    }
    public static Collection<LensCatalog.Lens> all() {
        var snapshot = catalog;
        return snapshot == null ? List.of() : snapshot.lenses();
    }
    public static LensCatalog.Lens byAttribute(String id) {
        var snapshot = catalog;
        return snapshot == null ? null : snapshot.forAttribute(id);
    }
}
