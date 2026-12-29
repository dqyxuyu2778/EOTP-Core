package dev.eotp.core.processing.scripted;

import java.util.*;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.chinaex123.create_more_catalysts.data.recipe.FanRecipe;
import com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Item;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

/** Native implementation adapters only. Content is declared by external startup scripts. */
public final class ProcessingRegistry {
    private static final Map<ResourceLocation, FanDefinition> FANS = new LinkedHashMap<>();
    private static final Map<ResourceLocation, GooDefinition> GOOS = new LinkedHashMap<>();
    private static final Map<ResourceLocation, ClusterDefinition> CLUSTERS = new LinkedHashMap<>();
    private static final Set<ResourceLocation> ITEM_IDS = new HashSet<>();
    private static boolean frozen;
    private static volatile long recipeEpoch;
    private ProcessingRegistry() {}
    public static Collection<FanDefinition> fans() { return Collections.unmodifiableCollection(FANS.values()); }
    public static Collection<GooDefinition> goos() { return Collections.unmodifiableCollection(GOOS.values()); }
    public static Collection<ClusterDefinition> clusters() { return Collections.unmodifiableCollection(CLUSTERS.values()); }
    public static boolean frozen() { return frozen; }
    public static long recipeEpoch() { return recipeEpoch; }
    static void checkOpen() { if (frozen) throw new IllegalStateException("Processing types require a full restart; startup registration is closed"); }
    static ResourceLocation id(String value) { return ResourceLocation.parse(value); }
    static void add(FanDefinition d) {
        checkOpen();
        if (FANS.containsKey(d.id) || GOOS.containsKey(d.id)) throw new IllegalArgumentException("Duplicate recipe type: " + d.id);
        FANS.put(d.id, d);
    }
    static void add(GooDefinition d) {
        checkOpen();
        if (FANS.containsKey(d.id) || GOOS.containsKey(d.id) || ITEM_IDS.contains(d.id)) throw new IllegalArgumentException("Duplicate goo/item type: " + d.id);
        ITEM_IDS.add(d.id); GOOS.put(d.id, d);
    }
    static void add(ClusterDefinition d) {
        checkOpen();
        if (d.id.equals(d.resourceId) || ITEM_IDS.contains(d.id) || ITEM_IDS.contains(d.resourceId)) throw new IllegalArgumentException("Duplicate cluster/resource: " + d.id);
        ITEM_IDS.add(d.id); ITEM_IDS.add(d.resourceId); CLUSTERS.put(d.id, d);
    }
    public static void register(IEventBus bus) {
        bus.addListener(ProcessingRegistry::registerObjects);
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent e) -> { if (e.getPlayer() == null) recipeEpoch++; });
    }
    private static void registerObjects(RegisterEvent e) {
        // KubeJS loads startup declarations during mod construction, before registry events.
        frozen = true;
        e.register(Registries.BLOCK, h -> {
            GOOS.values().forEach(d -> { d.block = new ScriptedGooBlock(d); h.register(d.id, d.block); });
            CLUSTERS.values().forEach(d -> { d.block = d.createBlock(); h.register(d.id, d.block); });
        });
        e.register(Registries.ITEM, h -> {
            GOOS.values().forEach(d -> { d.item = new GooBlock_Item(d.block, new Item.Properties()); h.register(d.id, d.item); });
            CLUSTERS.values().forEach(d -> {
                d.item = new BlockItem(d.block, new Item.Properties()); d.resource = new Item(new Item.Properties());
                h.register(d.id, d.item); h.register(d.resourceId, d.resource);
            });
        });
        e.register(Registries.BLOCK_ENTITY_TYPE, h -> GOOS.values().forEach(d -> {
            d.entityType = BlockEntityType.Builder.of((pos, state) -> new ScriptedGooEntity(d, pos, state), d.block).build(null);
            h.register(d.id, d.entityType);
        }));
        e.register(Registries.RECIPE_TYPE, h -> {
            FANS.values().forEach(d -> h.register(d.id, RecipeType.simple(d.id)));
            GOOS.values().forEach(d -> { d.recipeType = RecipeType.simple(d.id); h.register(d.id, d.recipeType); });
        });
        e.register(Registries.RECIPE_SERIALIZER, h -> {
            FANS.values().forEach(d -> h.register(d.id, new StandardProcessingRecipe.Serializer<>(p -> new FanRecipe(d.recipes, p))));
            GOOS.values().forEach(d -> { d.serializer = new ScriptedGooRecipe.Serializer(d); h.register(d.id, d.serializer); });
        });
        e.register(CreateRegistries.FAN_PROCESSING_TYPE, h -> FANS.values().forEach(d -> h.register(d.id, new ScriptedFanType(d))));
    }
    public static void display(CreativeModeTab.Output out) {
        GOOS.values().forEach(d -> out.accept(d.item));
        CLUSTERS.values().forEach(d -> { out.accept(d.item); out.accept(d.resource); });
    }
}
