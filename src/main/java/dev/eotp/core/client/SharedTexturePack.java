package dev.eotp.core.client;

import dev.eotp.core.EOTPCore;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.resource.EmptyPackResources;

@EventBusSubscriber(modid=EOTPCore.MOD_ID, value=Dist.CLIENT, bus=EventBusSubscriber.Bus.MOD)
public final class SharedTexturePack extends EmptyPackResources {
    private static final String MANIFEST = "/eotp_templates/texture-aliases.tsv";
    private final Map<ResourceLocation, IoSupplier<InputStream>> files = new HashMap<>();

    @SubscribeEvent public static void add(AddPackFindersEvent event) {
        var type = PackType.CLIENT_RESOURCES;
        // Exploded development resources already contain the original PNGs.
        if (event.getPackType() != type || SharedTexturePack.class.getResource(MANIFEST) == null) return;
        var title = Component.literal("EOTP Shared Textures");
        var info = new PackLocationInfo("eotp_shared_textures", title, PackSource.BUILT_IN, Optional.empty());
        var meta = new PackMetadataSection(title, SharedConstants.getCurrentVersion().getPackVersion(type));
        event.addRepositorySource(sink -> sink.accept(Objects.requireNonNull(Pack.readMetaAndCreate(info,
                new EmptyResourcesSupplier(meta) {
                    @Override public PackResources openPrimary(PackLocationInfo id) { return new SharedTexturePack(id, meta); }
                }, type, new PackSelectionConfig(true, Pack.Position.BOTTOM, true)))));
    }
    SharedTexturePack(PackLocationInfo id, PackMetadataSection meta) {
        super(id, meta);
        try (var in = new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                SharedTexturePack.class.getResourceAsStream(MANIFEST)), StandardCharsets.US_ASCII))) {
            for (String line; (line = in.readLine()) != null;) {
                String[] pair = line.split("\t", 2);
                String prefix = "assets/eotp_core/";
                if (pair.length != 2 || !pair[0].startsWith(prefix) || !pair[1].startsWith(prefix))
                    throw new IOException("Invalid shared texture entry " + line);
                var key = ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID, pair[0].substring(prefix.length()));
                if (SharedTexturePack.class.getResource("/" + pair[1] + ".mcmeta") != null)
                    files.put(key.withSuffix(".mcmeta"), () -> SharedTexturePack.class.getResourceAsStream("/" + pair[1] + ".mcmeta"));
                files.put(key, () -> {
                    var stream = SharedTexturePack.class.getResourceAsStream("/" + pair[1]);
                    if (stream == null) throw new FileNotFoundException(pair[1]);
                    return stream;
                });
            }
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }
    @Override public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? Set.of(EOTPCore.MOD_ID) : Set.of();
    }
    @Override public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
        return type == PackType.CLIENT_RESOURCES ? files.get(id) : null;
    }
    @Override public void listResources(PackType type, String namespace, String path, ResourceOutput out) {
        if (type != PackType.CLIENT_RESOURCES || !EOTPCore.MOD_ID.equals(namespace)) return;
        String prefix = path.isEmpty() ? "" : path + "/";
        files.forEach((id, supplier) -> { if (id.getPath().startsWith(prefix)) out.accept(id, supplier); });
    }
}
