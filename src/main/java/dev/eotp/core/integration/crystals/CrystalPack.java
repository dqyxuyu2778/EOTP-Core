package dev.eotp.core.integration.crystals;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.resource.EmptyPackResources;

final class CrystalPack extends EmptyPackResources {
    private static final Gson GSON=new Gson();
    private final PackType domain;
    private final CrystalCatalog catalog;
    private final Map<String, Map<ResourceLocation, IoSupplier<InputStream>>> files = new HashMap<>();
    private final Set<String> namespaces;
    static void add(AddPackFindersEvent event){
        var domain=event.getPackType();
        var title=Component.literal("EOTP Crystal Types");
        var info=new PackLocationInfo("eotp_crystal_types",title,PackSource.BUILT_IN,Optional.empty());
        var meta=new PackMetadataSection(title,SharedConstants.getCurrentVersion().getPackVersion(domain));
        var resources = supplier(meta, domain, CrystalTypes::catalog);
        event.addRepositorySource(consumer -> consumer.accept(Objects.requireNonNull(Pack.readMetaAndCreate(
                info, resources, domain, new PackSelectionConfig(true, Pack.Position.BOTTOM, true)))));
    }

    // Metadata probes need no models or loot. The catalog is fixed at registry time and these
    // in-memory packs own no open files, so full opens can share the bytes across reloads.
    static Pack.ResourcesSupplier supplier(PackMetadataSection meta, PackType domain, Supplier<CrystalCatalog> definitions) {
        return new EmptyResourcesSupplier(meta) {
            private CrystalPack pack;

            @Override public synchronized PackResources openFull(PackLocationInfo id, Pack.Metadata info) {
                var current = definitions.get();
                if (pack == null || pack.catalog != current) pack = new CrystalPack(id, meta, domain, current);
                return pack;
            }
        };
    }

    private CrystalPack(PackLocationInfo id, PackMetadataSection meta, PackType domain, CrystalCatalog catalog) {
        super(id, meta);
        this.domain = domain;
        this.catalog = catalog;
        if(domain==PackType.CLIENT_RESOURCES)client();else server();
        namespaces = Set.copyOf(files.keySet());
    }
    private void put(String ns,String path,Object json){
        var id = ResourceLocation.fromNamespaceAndPath(ns, path + ".json");
        byte[] bytes = GSON.toJson(json).getBytes(StandardCharsets.UTF_8);
        files.computeIfAbsent(ns, ignored -> new LinkedHashMap<>()).put(id, () -> new ByteArrayInputStream(bytes));
    }
    private void put(String path,Object json){put("eotp_core",path,json);}
    private static String local(String path){return "eotp_core:"+path;}
    private void model(String path,String parent){put("models/"+path,Map.of("parent",parent));}
    private static String language(String kind,String path){return kind+".eotp_core."+path.replace('/','.');}
    private void client(){
        Map<String,String> en=new LinkedHashMap<>(),zh=new LinkedHashMap<>();
        for (var type : catalog.crystals().values()) {
            if (type.itemModel() == null) continue;
            String path = CrystalTypes.shard(type.id());
            model("item/" + path, type.itemModel());
            en.put(language("item",path), type.en());
            zh.put(language("item",path), type.zh());
        }
        for(var c:catalog.clusters().values()){
            var type = catalog.crystals().get(c.crystal());
            String cluster=CrystalTypes.cluster(c.id());
            String model=local("block/"+cluster);
            String layer = c.rainbow() ? "minecraft:translucent" : "minecraft:cutout";
            if (c.nativeMature() == null) {
                var base=new LinkedHashMap<String,Object>();
                if(c.clusterModel()!=null){base.put("parent",c.clusterModel());}
                else {
                    base.put("parent",c.color()==null ? "minecraft:block/cross" : "minecraft:block/tinted_cross");
                    base.put("textures",Map.of("cross",c.color()==null ? c.crossTexture() : gray("cluster")));
                }
                base.put("render_type",layer);
                put("models/block/"+cluster,base);
                directionalState(cluster, model);
                model("item/"+cluster,c.inventoryModel()==null ? model : c.inventoryModel());
            }
            for(int stage=0;stage<CrystalTypes.BUD_SIZES.size();stage++){
                String path=CrystalTypes.bud(c.id(),stage);
                String budModel=local("block/"+path);
                if(c.color()!=null && c.budModels()==null && c.budTextures()==null){
                    put("models/block/"+path,Map.of("parent","minecraft:block/tinted_cross","render_type","minecraft:cutout",
                            "textures",Map.of("cross",gray(CrystalTypes.BUD_SIZES.get(stage)))));
                }else if(c.budModels()!=null){
                    put("models/block/"+path,Map.of("parent",c.budModels().get(stage),"render_type",layer));
                }else if(c.budTextures()!=null){
                    put("models/block/"+path,Map.of("parent","minecraft:block/cross","render_type","minecraft:cutout",
                            "textures",Map.of("cross",c.budTextures().get(stage))));
                }else{
                    double scale=(stage+2)/5.0;
                    put("models/block/"+path,Map.of("parent",model,"render_type",layer,"transform",Map.of("origin",List.of(0.5,0,0.5),"scale",List.of(scale,scale,scale))));
                }
                directionalState(path, budModel);
                if(c.budItemTextures()!=null){
                    put("models/item/"+path,Map.of("parent","minecraft:item/generated",
                            "textures",Map.of("layer0",c.budItemTextures().get(stage))));
                }else model("item/"+path,budModel);
                en.put(language("block",path),List.of("Small ","Medium ","Large ").get(stage)+type.en()+" Bud");
                zh.put(language("block",path),List.of("小型","中型","大型").get(stage)+type.zh()+"芽");
            }
            if (c.nativeMature() == null) {
                en.put(language("block",cluster),type.en()+" Cluster");
                zh.put(language("block",cluster),type.zh()+"簇");
            }
        }
        for(var m:catalog.mothers().values()){
            String path=CrystalTypes.mother(m.id());
            String blockModel=m.model();
            if (blockModel == null) {
                String modelPath="block/crystal_catalog/budding/"+m.id();
                boolean tinted=m.color()!=null;
                put("models/"+modelPath, Map.of("parent", tinted ? local("block/crystal_catalog/tinted_cube") : "minecraft:block/cube_all",
                        "textures",Map.of("all", tinted ? gray("mother") : m.texture())));
                blockModel=local(modelPath);
            }
            put("blockstates/"+path,Map.of("variants",Map.of("",Map.of("model",blockModel))));
            model("item/"+path,m.inventoryModel()==null?blockModel:m.inventoryModel());
            en.put(language("block",path),m.en());zh.put(language("block",path),m.zh());
        }
        put("lang/en_us",en);put("lang/zh_cn",zh);
    }
    private void directionalState(String path, String model) {
        var turns = new LinkedHashMap<String, Map<String, Object>>();
        turns.put("facing=up", Map.of("model", model));
        turns.put("facing=down", Map.of("model", model, "x", 180));
        int angle = 0;
        for (String face : List.of("north", "east", "south", "west")) {
            turns.put("facing=" + face, Map.of("model", model, "x", 90, "y", angle));
            angle += 90;
        }
        put("blockstates/" + path, Map.of("variants", turns));
    }

    private static String gray(String name) { return local("block/crystal_catalog/neutral_" + name); }
    private static Object pool(String item,Object conditions){
        return Map.of("rolls",1,"conditions",conditions,"entries",List.of(Map.of("type","minecraft:item","name",item)));
    }
    // The 1.21.1 vanilla loot table, with only the three output names parameterized.
    private static String amethystLootTemplate() {
        try (var input = Objects.requireNonNull(CrystalPack.class.getResourceAsStream("/eotp_templates/amethyst_cluster.json"))) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private void server(){
        List<String> mineable=new ArrayList<>(),buds=new ArrayList<>();
        for(var m:catalog.mothers().values()){
            String path=CrystalTypes.mother(m.id()),id=local(path);mineable.add(id);buds.add(id);
            put("loot_table/blocks/"+path,Map.of("type","minecraft:block","pools",List.of(pool(id,List.of(Map.of("condition","minecraft:survives_explosion"))))));
        }
        var template = JsonParser.parseString(amethystLootTemplate()).getAsJsonObject();
        var silk = Map.of("condition","minecraft:match_tool","predicate",Map.of("predicates",Map.of("minecraft:enchantments",List.of(Map.of("enchantments","minecraft:silk_touch","levels",Map.of("min",1))))));
        var ironRequired = new ArrayList<>(mineable);
        for(var c:catalog.clusters().values()){
            if (c.nativeMature() == null) {
                String path=CrystalTypes.cluster(c.id()),shard=c.drop();mineable.add(local(path));
                var loot = template.deepCopy();
                var choices = loot.getAsJsonArray("pools").get(0).getAsJsonObject()
                        .getAsJsonArray("entries").get(0).getAsJsonObject().getAsJsonArray("children");
                choices.get(0).getAsJsonObject().addProperty("name", local(path));
                for (var entry : choices.get(1).getAsJsonObject().getAsJsonArray("children"))
                    entry.getAsJsonObject().addProperty("name", shard);
                loot.addProperty("random_sequence", local("blocks/" + path));
                put("loot_table/blocks/" + path, loot);
            }
            for(int stage=0;stage<CrystalTypes.BUD_SIZES.size();stage++){
                String bud=CrystalTypes.bud(c.id(),stage);mineable.add(local(bud));ironRequired.add(local(bud));
                put("loot_table/blocks/"+bud,Map.of("type","minecraft:block","pools",List.of(pool(local(bud),List.of(silk)))));
            }
        }
        for(var type:catalog.crystals().values()){
            put("c","tags/item/gem/"+type.id(),Map.of("values",List.of(type.itemId())));
        }
        put("minecraft","tags/block/mineable/pickaxe",Map.of("values",mineable));
        put("minecraft","tags/block/needs_iron_tool",Map.of("values",ironRequired));
        for(String kind:List.of("block","item"))put("c","tags/"+kind+"/budding_blocks",Map.of("values",buds));
        var banned=catalog.replacements().keySet().stream().map(id->Map.of("id",id.toString(),"required",false)).toList();
        put("tags/item/replaced_crystal_mothers",Map.of("values",banned));
        put("c","tags/item/hidden_from_recipe_viewers",Map.of("values",List.of("#eotp_core:replaced_crystal_mothers")));
    }
    @Override public Set<String> getNamespaces(PackType type) {
        return type == domain ? namespaces : Set.of();
    }
    @Override public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
        return type == domain ? files.getOrDefault(id.getNamespace(), Map.of()).get(id) : null;
    }
    @Override public void listResources(PackType type, String ns, String path, ResourceOutput out) {
        if (type != domain) return;
        String prefix = path.isEmpty() ? "" : path + "/";
        files.getOrDefault(ns, Map.of()).forEach((id, stream) -> {
            if (id.getPath().startsWith(prefix)) out.accept(id, stream);
        });
    }
}
