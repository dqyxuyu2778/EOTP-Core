package dev.eotp.core.compat.chemlib;

import dev.eotp.core.EOTPCore;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/** ChemLib draws the table, its cards, painting and held item as textures with baked lettering. */
public final class PeriodicTableClient {
    private PeriodicTableClient() {}

    static void register(IEventBus bus) {
        bus.addListener(PeriodicTableClient::addLanguagePack);
    }

    static void open() {
        Minecraft.getInstance().setScreen(new OtherworldTableScreen());
    }

    private static void addLanguagePack(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) return;
        var mod = ModList.get().getModContainerById(EOTPCore.MOD_ID).orElseThrow().getModInfo();
        Path directory = mod.getOwningFile().getFile().findResource("resourcepacks", "periodic_zh_cn");
        var pack = Pack.readMetaAndCreate(
                new PackLocationInfo("eotp_core:periodic_zh_cn", Component.literal("EOTP · 元素周期表"),
                        PackSource.BUILT_IN, Optional.empty()),
                BuiltInPackSource.fromName(location -> new ChineseTables(location, directory, ChineseTables::enabled)),
                PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Pack.Position.TOP, false));
        if (pack != null) event.addRepositorySource(sink -> sink.accept(pack.hidden()));
    }

    // Keep the upstream screen, registry and all other locales. Atlas stitching uses listResources,
    // while the two screens resolve individual textures with getResource.
    static final class ChineseTables extends PathPackResources {
        private final BooleanSupplier selected;

        ChineseTables(PackLocationInfo location, Path path, BooleanSupplier selected) {
            super(location, path);
            this.selected = selected;
        }

        private static boolean enabled() {
            var game = Minecraft.getInstance();
            if (game == null) return false;
            var manager = game.getLanguageManager();
            String language = manager != null ? manager.getSelected()
                    : game.options != null ? game.options.languageCode : null;
            return "zh_cn".equals(language);
        }

        @Override
        public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
            return selected.getAsBoolean() ? super.getResource(type, location) : null;
        }

        @Override
        public void listResources(PackType type, String namespace, String path, PackResources.ResourceOutput sink) {
            if (selected.getAsBoolean()) super.listResources(type, namespace, path, sink);
        }
    }
}
