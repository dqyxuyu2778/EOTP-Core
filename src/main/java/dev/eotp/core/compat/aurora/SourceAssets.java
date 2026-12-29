package dev.eotp.core.compat.aurora;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.imageio.stream.*;

import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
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

/** Generated client assets for startup declarations. No external files are changed. */
final class SourceAssets extends EmptyPackResources {
    private static final Gson JSON = new Gson();
    private final PackType domain;
    private final Map<ResourceLocation,byte[]> files = new LinkedHashMap<>();
    private final Set<String> namespaces;

    static void add(AddPackFindersEvent event) {
        var domain = event.getPackType();
        if (domain != PackType.CLIENT_RESOURCES || SpecialSource.all().size()==SpecialSource.BUILTINS.size()) return;
        var title = Component.literal("EOTP Special Sources");
        var info = new PackLocationInfo("eotp_special_sources", title, PackSource.BUILT_IN, Optional.empty());
        var meta = new PackMetadataSection(title, SharedConstants.getCurrentVersion().getPackVersion(domain));
        var supplier = new EmptyResourcesSupplier(meta) {
            private SourceAssets cache;
            @Override public synchronized PackResources openFull(PackLocationInfo location, Pack.Metadata data) {
                if (cache == null) cache = new SourceAssets(location, meta, domain, SpecialSource.all());
                return cache;
            }
        };
        event.addRepositorySource(out -> out.accept(Objects.requireNonNull(Pack.readMetaAndCreate(
                info, supplier, domain, new PackSelectionConfig(true, Pack.Position.TOP, true)))));
    }

    SourceAssets(PackLocationInfo info, PackMetadataSection meta, PackType type, List<SpecialSource> catalog) {
        super(info, meta);
        domain = type;
        namespaces = Set.of("eotp_core", "ars_nouveau");
        try { generate(catalog); }
        catch (IOException ex) { throw new UncheckedIOException("Constructing special source resources",ex); }
    }

    private void put(String path, Object value) {
        files.put(ResourceLocation.parse(path+".json"),JSON.toJson(value).getBytes(StandardCharsets.UTF_8));
    }
    private static InputStream asset(String path) throws IOException {
        var in = SourceAssets.class.getResourceAsStream("/assets/" + path);
        if (in == null) throw new FileNotFoundException(path);
        return in;
    }
    private static JsonObject json(String path) throws IOException {
        try (var in = new InputStreamReader(asset(path+".json"),StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        }
    }
    private void generate(List<SpecialSource> catalog) throws IOException {
        var jars=json("ars_nouveau/blockstates/source_jar");
        var item=json("ars_nouveau/models/item/source_jar");
        var extended=json("eotp_core/blockstates/me_extended_source_jar");
        var zh=new LinkedHashMap<String,String>();
        var en=new LinkedHashMap<String,String>();
        for (var kind:catalog) {
            if (!kind.custom()) continue;
            var spec=kind.definition();
            String suffix=kind.assetPath();
            String model="eotp_core:block/"+suffix;
            String texture=kind.texture().toString();
            if (spec.texture()==null) {
                generateTexture("steam_source",suffix,spec);
                try (var in=asset("eotp_core/textures/block/steam_source.png.mcmeta")) {
                    files.put(ResourceLocation.parse("eotp_core:textures/block/"+suffix+".png.mcmeta"),in.readAllBytes());
                }
            }
            generateTexture("me_extended_source_jar/mark_steam_source","marks/"+suffix,spec);
            put("eotp_core:models/block/enchanting/"+suffix,Map.of("parent","minecraft:block/cube_all","textures",Map.of("all",texture)));
            put("eotp_core:models/block/"+suffix+"/marked",Map.of("parent","eotp_core:block/me_extended_source_jar",
                    "textures",Map.of("mark","eotp_core:block/marks/"+suffix)));
            int rotation=0;
            for (String direction:List.of("north","east","south","west")) {
                extended.getAsJsonObject("variants").add("facing="+direction+",mark="+SourceProperty.nameOf(kind),
                        JSON.toJsonTree(Map.of("model",model+"/marked","y",rotation)));
                rotation+=90;
            }
            for (int i=0;i<=11;i++) {
                String name="source_jar"+(i==0?"0":i==1?"_sliver":Integer.toString((i-1)*10));
                String stage=model+"/"+name;
                put("eotp_core:models/block/"+suffix+"/"+name,Map.of("parent","ars_nouveau:block/source_jar/"+name,
                        "textures",Map.of("0",texture,"particle",texture)));
                jars.getAsJsonObject("variants").add("fill="+i+",eotp_aurora="+SourceProperty.nameOf(kind),
                        JSON.toJsonTree(Map.of("model",stage)));
                if (i>0) item.getAsJsonArray("overrides").add(JSON.toJsonTree(Map.of(
                        "predicate", Map.of(kind.id.toString(),i==1?.01:(i-1)/10.0),"model",stage)));
            }
            put("eotp_core:particles/"+suffix,Map.of("textures",List.of("ars_nouveau:particle_glow")));
            en.put(kind.translationKey(),spec.en());
            zh.put(kind.translationKey(),spec.zh());
        }
        put("eotp_core:lang/en_us",en);
        put("eotp_core:lang/zh_cn",zh);
        put("ars_nouveau:blockstates/source_jar",jars);
        put("ars_nouveau:models/item/source_jar",item);
        put("eotp_core:blockstates/me_extended_source_jar",extended);
    }

    // Only at resource reload. Keep the Core template's animation and opacity.
    private void generateTexture(String template,String target,SourceDefinition spec) throws IOException {
        try (var in=asset("eotp_core/textures/block/"+template+".png")) {
            BufferedImage source=ImageIO.read(new MemoryCacheImageInputStream(in));
            BufferedImage image=new BufferedImage(source.getWidth(),source.getHeight(),BufferedImage.TYPE_INT_ARGB);
            for (int y=0;y<source.getHeight();y++) for (int x=0;x<source.getWidth();x++) {
                int pixel=source.getRGB(x,y);
                int light=(((pixel>>16)&255)*3 + ((pixel>>8)&255)*6 + (pixel&255))/10;
                int out=pixel & 0xff000000;
                for (int shift=0;shift<24;shift+=8) {
                    int a=(spec.color()>>shift)&255, b=(spec.highlight()>>shift)&255;
                    out|=(light<=175 ? a*light/175 : a+(b-a)*(light-175)/80)<<shift;
                }
                image.setRGB(x,y,out);
            }
            var bytes=new ByteArrayOutputStream();
            try (var stream=new MemoryCacheImageOutputStream(bytes)) { ImageIO.write(image,"png",stream); }
            files.put(ResourceLocation.parse("eotp_core:textures/block/"+target+".png"),bytes.toByteArray());
        }
    }

    @Override public Set<String> getNamespaces(PackType type) {
        return type == domain ? namespaces : Set.of();
    }
    @Override public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
        byte[] data = type == domain ? files.get(id) : null;
        return data == null ? null : () -> new ByteArrayInputStream(data);
    }
    @Override public void listResources(PackType type, String ns, String path, ResourceOutput out) {
        if (type != domain) return;
        String prefix = path.isEmpty() ? "" : path + "/";
        files.forEach((id, bytes) -> {
            if (ns.equals(id.getNamespace()) && id.getPath().startsWith(prefix))
                out.accept(id, () -> new ByteArrayInputStream(bytes));
        });
    }
}
