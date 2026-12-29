package dev.eotp.core.engraving;

import com.google.gson.Gson;
import dev.eotp.core.EOTPCore;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.resource.EmptyPackResources;

/** Add-on drawings use the same silver frame and UVs as the built-in blank.
 * Generated for add-on boards and extra/overridden JSON files. Nothing is written to the game directory. */
final class PhotomaskPack extends EmptyPackResources {
    private static final PackType CLIENT = PackType.CLIENT_RESOURCES;
    private static final Gson GSON = new Gson();
    private final Map<ResourceLocation,byte[]> files = new HashMap<>();

    static void add(AddPackFindersEvent event) {
        if (event.getPackType() != CLIENT) return;
        var title = Component.literal("EOTP Photomasks");
        var loc = new PackLocationInfo("eotp_photomasks", title, PackSource.BUILT_IN, Optional.empty());
        var meta = new PackMetadataSection(title, SharedConstants.getCurrentVersion().getPackVersion(CLIENT));
        var provider = new EmptyResourcesSupplier(meta) {
            private PhotomaskPack cache;
            @Override public synchronized PackResources openFull(PackLocationInfo id, Pack.Metadata info) {
                if (cache == null) cache = new PhotomaskPack(id, meta);
                return cache;
            }
        };
        event.addRepositorySource(out -> out.accept(Objects.requireNonNull(Pack.readMetaAndCreate(
                loc, provider, CLIENT, new PackSelectionConfig(true, Pack.Position.TOP, false)))));
    }

    private PhotomaskPack(PackLocationInfo id, PackMetadataSection meta) {
        super(id, meta);
        for (String key : Circuits.GENERATED_MASKS) {
            try {
                files.putAll(assets(Circuits.TYPES.get(key)));
            } catch (IOException e) {
                throw new IllegalStateException("Cannot create photomask assets for " + key, e);
            }
        }
    }

    static Map<ResourceLocation,byte[]> assets(CircuitPattern pattern) throws IOException {
        String item = "item/" + ResourceLocation.parse(pattern.item()).getPath();
        String model = "block/generated_mask/" + pattern.key();
        var icon = readFrame("item");
        var atlas = readFrame("block/laser_engraver");
        int ink = 0xff000000 | pattern.color();
        int bright = mix(ink, -1, 44);
        int dark = mix(0xff16172a, ink, 46);
        for (int y=3; y<=11; y++) for (int x=3; x<=11; x++) {
            int sum=x+y;
            int rate = x==3 || y==3 ? 10 : sum<11 ? 30 : sum==13 || sum==14 ? 36 : sum<14 ? 19 : 14;
            icon.setRGB(x,y,mix(0xff16172a,dark,rate));
        }
        for (int x=6; x<=8; x++) {
            icon.setRGB(x,13,bright);
            icon.setRGB(x,14,dark);
        }
        // Draw shadows, then tracks, then luminous contacts. Vertex order must not change an icon.
        for (int pass=0; pass<3; pass++) for (int edge : pattern.edges()) {
            int a=edge/25, b=edge%25;
            int x=3+(a%5)*2,y=3+(a/5)*2,u=3+(b%5)*2,v=3+(b/5)*2;
            int mx=(x+u)/2,my=(y+v)/2;
            if (pass==0) {
                if (y<11) icon.setRGB(x,y+1,dark);
                if (v<11) icon.setRGB(u,v+1,dark);
                if (my<11) icon.setRGB(mx,my+1,dark);
            } else if (pass==1) icon.setRGB(mx,my,ink);
            else {
                icon.setRGB(x,y,a==12 ? -1 : bright);
                icon.setRGB(u,v,b==12 ? -1 : bright);
            }
        }
        for (int y=0; y<64; y++) for (int x=0; x<64; x++)
            atlas.setRGB(x,y,icon.getRGB(x/4,y/4));
        // UV island of the small front contact.
        for (int y=0; y<2; y++) for (int x=108; x<110; x++) atlas.setRGB(x,y,ink);
        return Map.of(path("textures/"+item+".png"), png(icon), path("textures/"+model+".png"), png(atlas),
                path("models/"+item+".json"), json("minecraft:item/generated",Map.of("layer0",path(item).toString())),
                path("models/"+model+".json"), json("eotp_core:block/photomask_blank",
                        Map.of("0",path(model).toString(),"particle",path(model).toString())));
    }

    private static ResourceLocation path(String id) { return ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID,id); }
    private static byte[] json(String parent,Map<String,String> textures) {
        return GSON.toJson(Map.of("parent",parent,"textures",textures)).getBytes(StandardCharsets.UTF_8);
    }
    private static BufferedImage readFrame(String dir) throws IOException {
        try (var stream=PhotomaskPack.class.getResourceAsStream("/assets/eotp_core/textures/"+dir+"/photomask_blank.png")) {
            return ImageIO.read(Objects.requireNonNull(stream));
        }
    }
    private static byte[] png(BufferedImage image) throws IOException {
        var bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", bytes)) throw new IOException("Missing PNG encoder");
        return bytes.toByteArray();
    }
    private static int mix(int a,int b,int percent) {
        int rgb=0xff000000;
        for(int s=0; s<=16; s+=8)
            rgb |= (((a>>s&255)*(100-percent)+(b>>s&255)*percent)/100)<<s;
        return rgb;
    }
    @Override public Set<String> getNamespaces(PackType type) {
        return type == CLIENT ? Set.of(EOTPCore.MOD_ID) : Set.of();
    }
    @Override public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
        byte[] data = files.get(id);
        return type == CLIENT && data != null ? () -> new ByteArrayInputStream(data) : null;
    }
    @Override public void listResources(PackType type,String ns,String path,ResourceOutput out) {
        if (type != CLIENT || !ns.equals(EOTPCore.MOD_ID)) return;
        String prefix = path.isEmpty() ? "" : path + "/";
        files.forEach((id,data)->{
            if (id.getPath().startsWith(prefix)) out.accept(id,()->new ByteArrayInputStream(data));
        });
    }
}
