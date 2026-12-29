package dev.eotp.core.integration.behemoth;

import dev.eotp.core.EOTPCore;
import java.io.*;
import java.util.*;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.resource.EmptyPackResources;

final class HymnSkinPack extends EmptyPackResources {
    private final Map<ResourceLocation, IoSupplier<InputStream>> skins = new HashMap<>();

    static void add(AddPackFindersEvent event) {
        var domain = PackType.CLIENT_RESOURCES;
        if (event.getPackType() != domain) return;
        var title = Component.literal("EOTP Hymn Behemoth");
        var info = new PackLocationInfo("eotp_hymn_behemoth", title, PackSource.BUILT_IN, Optional.empty());
        var meta = new PackMetadataSection(title, SharedConstants.getCurrentVersion().getPackVersion(domain));
        event.addRepositorySource(consumer -> consumer.accept(Objects.requireNonNull(Pack.readMetaAndCreate(info,
                new EmptyResourcesSupplier(meta) {
                    @Override public PackResources openPrimary(PackLocationInfo id) {
                        return new HymnSkinPack(id, meta);
                    }
                }, domain, new PackSelectionConfig(true, Pack.Position.BOTTOM, true)))));
    }

    HymnSkinPack(PackLocationInfo id, PackMetadataSection meta) {
        super(id, meta);
        try (var in = new DataInputStream(Objects.requireNonNull(
                HymnSkinPack.class.getResourceAsStream("/eotp_templates/hymn_skins.bin")))) {
            if (in.readInt() != 0x48534B31) throw new IOException("Bad Hymn skin header");
            byte[] header = section(in), raster = section(in);
            if (in.readInt() != HymnRig.SKINS.length) throw new IOException("Bad Hymn skin count");
            for (var skin : HymnRig.SKINS) {
                byte[] colors = section(in);
                skins.put(skin, () -> new SequenceInputStream(Collections.enumeration(List.of(
                        new ByteArrayInputStream(header), new ByteArrayInputStream(colors), new ByteArrayInputStream(raster)))));
            }
            if (in.read() != -1) throw new IOException("Trailing Hymn skin data");
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot open Hymn Behemoth skins", ex);
        }
    }

    private static byte[] section(DataInputStream in) throws IOException {
        int size = in.readInt();
        if (size <= 0 || size > 1048576) throw new IOException("Invalid Hymn skin section size " + size);
        byte[] data = new byte[size];
        in.readFully(data);
        return data;
    }

    @Override public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? Set.of(EOTPCore.MOD_ID) : Set.of();
    }

    @Override public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
        return type == PackType.CLIENT_RESOURCES ? skins.get(id) : null;
    }

    @Override public void listResources(PackType type, String namespace, String path, ResourceOutput out) {
        if (type != PackType.CLIENT_RESOURCES || !EOTPCore.MOD_ID.equals(namespace)) return;
        String prefix = path.isEmpty() ? "" : path + "/";
        skins.forEach((id, texture) -> {
            if (id.getPath().startsWith(prefix)) out.accept(id, texture);
        });
    }
}
