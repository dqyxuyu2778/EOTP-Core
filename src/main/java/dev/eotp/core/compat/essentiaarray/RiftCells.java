package dev.eotp.core.compat.essentiaarray;

import appeng.api.stacks.AEKeyType;
import com.appliedastralsorcery.lumen.LumenKeyType;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.emberae.EmberKeyType;
import java.util.function.Supplier;
import net.neoforged.fml.ModList;
import thaumicenergistics_ce.integration.ae2.AEssentiaKeyType;

public final class RiftCells {
    private RiftCells() {}
    static void register() {
        register("essentia", () -> AEssentiaKeyType.INSTANCE);
        register("lumen", () -> LumenKeyType.INSTANCE);
        if (ModList.get().isLoaded("embers")) register("ember", () -> EmberKeyType.INSTANCE);
        if (ModList.get().isLoaded("arseng")) register("source", () -> gripe._90.arseng.me.key.SourceKeyType.TYPE);
    }
    private static void register(String resource, Supplier<AEKeyType> type) {
        String id = resource.equals("lumen") ? "rift_lumen_storage_cell_256m" : "rift_" + resource + "_cell_256m";
        EOTPCore.CELLS.put(id, EOTPCore.ITEMS.register(id, () -> new RiftCell(type.get())));
    }
}
