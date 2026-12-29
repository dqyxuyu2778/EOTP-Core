package dev.eotp.core.engraving;

import com.google.gson.JsonParser;
import dev.eotp.core.EOTPCore;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class Circuits {
    public static final TagKey<Item> TOOLS = TagKey.create(Registries.ITEM, EOTPCore.id("engraving_tools"));
    static final Map<String, CircuitPattern> TYPES = new LinkedHashMap<>();
    static final Map<String, DeferredBlock<CircuitBoard>> PLACED = new LinkedHashMap<>();
    static final Map<String, DeferredItem<PhotomaskItem>> MASKS = new LinkedHashMap<>();
    private static final Map<ResourceLocation, CircuitPattern> EXTERNAL_PLACEMENT = new HashMap<>();
    private static final Set<ResourceLocation> BOARDS = new HashSet<>(), SILICON = new HashSet<>();
    private static final List<DeferredItem<?>> PRODUCT_ITEMS = new ArrayList<>();
    static final Set<String> CUSTOM_MASKS = new HashSet<>();
    // Localized add-on masks also use the native JSON renderer, but keep their own translations.
    static final Set<String> GENERATED_MASKS = new HashSet<>();
    static final List<DeferredItem<Item>> ENGRAVERS = new ArrayList<>();
    static final DeferredItem<PhotomaskItem> BLANK = EOTPCore.ITEMS.register("photomask_blank", () -> new PhotomaskItem(null));
    static final Supplier<BlockEntityType<CircuitBoardEntity>> BOARD_ENTITY = EOTPCore.ENTITIES.register("circuit_board",
            () -> BlockEntityType.Builder.of(CircuitBoardEntity::new,
                    PLACED.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    static final Supplier<MenuType<EngravingMenu>> MENU = EOTPCore.MENUS.register("engraving",
            () -> IMenuTypeExtension.create(EngravingMenu::fromNetwork));
    static final Supplier<MenuType<LaserUI>> LASER_MENU = EOTPCore.MENUS.register("laser_engraver", LaserUI::buildType);
    static final DeferredBlock<LaserEngraver> LASER = EOTPCore.BLOCKS.register("laser_engraver",
            () -> new LaserEngraver(BlockBehaviour.Properties.of().strength(3.5F, 6F).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops().noOcclusion()));
    static final DeferredItem<BlockItem> LASER_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(LASER);
    static final Supplier<BlockEntityType<LaserEngraverEntity>> LASER_ENTITY = EOTPCore.ENTITIES.register("laser_engraver",
            () -> BlockEntityType.Builder.of(LaserEngraverEntity::new, LASER.get()).build(null));

    static final DeferredBlock<LaserEngraver> EXTENDED = EOTPCore.BLOCKS.register("extended_laser_engraver",
            () -> new LaserEngraver(BlockBehaviour.Properties.of().strength(3.5F, 6F).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops().noOcclusion()));
    static final DeferredItem<BlockItem> EXTENDED_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(EXTENDED);
    static final Supplier<BlockEntityType<LaserEngraverEntity>> EXTENDED_ENTITY = EOTPCore.ENTITIES.register("extended_laser_engraver",
            () -> BlockEntityType.Builder.of(LaserEngraverEntity::new, EXTENDED.get()).build(null));

    private Circuits() {}

    public static void register(IEventBus bus) {
        var mod = ModList.get().getModFileById(EOTPCore.MOD_ID).getFile();
        var extension = FMLPaths.CONFIGDIR.get().resolve(EOTPCore.MOD_ID).resolve("photomask");
        var definitions = CircuitPattern.load(mod.findResource("data", EOTPCore.MOD_ID, "photomask"),
                extension, ModList.get()::isLoaded);
        for (var pattern : definitions) {
            index(pattern);
            MASKS.put(pattern.key(), EOTPCore.ITEMS.register(ResourceLocation.parse(pattern.item()).getPath(),
                    () -> new PhotomaskItem(pattern)));
        }
        // The placed models and their loot tables exist for the bundled set only. Add-on masks may
        // instead target ANY pre-existing item in the machine without claiming another mod's ID.
        try (var boards = CircuitPattern.resource("/eotp_photomasks.json");
             var tools = CircuitPattern.resource("/eotp_engravers.json")) {
            for (var key : JsonParser.parseReader(boards).getAsJsonArray()) {
                var loaded = TYPES.get(key.getAsString());
                if (loaded != null) registerBoard(loaded);
            }
            for (var def : definitions) {
                if (!PLACED.containsKey(def.key()) || Files.isRegularFile(extension.resolve(def.key() + ".json")))
                    CUSTOM_MASKS.add(def.key());
                if (def.isAddon() || CUSTOM_MASKS.contains(def.key()) || def.key().equals("inverted_gravitite"))
                    GENERATED_MASKS.add(def.key());
            }
            for (var entry : JsonParser.parseReader(tools).getAsJsonArray()) {
                var data = entry.getAsJsonObject();
                String name = data.get("key").getAsString();
                int uses = data.get("uses").getAsInt();
                ENGRAVERS.add(EOTPCore.ITEMS.register(name + "_engraver", () -> {
                    var properties = new Item.Properties().durability(uses);
                    if (name.equals("netherite")) properties.fireResistant();
                    return new Item(properties);
                }));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read circuit inventory", e);
        }
        EOTPCore.TABS.register("engraving", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.eotp_core.engraving"))
                .icon(LASER_ITEM::toStack)
                .displayItems((params, out) -> {
                    out.accept(LASER_ITEM.get());
                    out.accept(EXTENDED_ITEM.get());
                    ENGRAVERS.forEach(t -> out.accept(t.get()));
                    PRODUCT_ITEMS.forEach(i -> out.accept(i.get()));
                    out.accept(BLANK.get());
                    MASKS.values().forEach(i -> out.accept(i.get()));
                }).build());
        NeoForge.EVENT_BUS.addListener(CircuitBoard::placeAE);
        bus.addListener((RegisterCapabilitiesEvent e) -> {
            for (var type : List.of(LASER_ENTITY.get(), EXTENDED_ENTITY.get())) {
                e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, LaserEngraverEntity::automation);
                e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type, LaserEngraverEntity::getEnergyStorage);
                e.registerBlockEntity(appeng.api.AECapabilities.CRANKABLE, type, LaserEngraverEntity::crankable);
                e.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST, type, (machine, ignored) -> machine);
            }
        });
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            appeng.blockentity.AEBaseBlockEntity.registerBlockEntityItem(LASER_ENTITY.get(), LASER_ITEM.get());
            appeng.blockentity.AEBaseBlockEntity.registerBlockEntityItem(EXTENDED_ENTITY.get(), EXTENDED_ITEM.get());
            for (var machine : List.of(LASER_ITEM.get(), EXTENDED_ITEM.get()))
                appeng.api.upgrades.Upgrades.add(appeng.core.definitions.AEItems.SPEED_CARD, machine, 4);
        }));
    }

    static void index(CircuitPattern def) {
        if (TYPES.putIfAbsent(def.key(), def) != null)
            throw new IllegalStateException("Duplicate circuit " + def.key());
        BOARDS.add(ResourceLocation.parse(def.board()));
        SILICON.add(ResourceLocation.parse(def.silicon()));
    }

    private static void registerBoard(CircuitPattern def) {
        var block = EOTPCore.BLOCKS.register("placed_" + def.key() + "_circuit", () ->
                new CircuitBoard(def, BlockBehaviour.Properties.of().strength(.35F).sound(SoundType.METAL)
                        .noOcclusion().noCollission()));
        PLACED.put(def.key(), block);
        var boardId = ResourceLocation.parse(def.board());
        if (boardId.getNamespace().equals(EOTPCore.MOD_ID)) {
            PRODUCT_ITEMS.add(EOTPCore.ITEMS.register(boardId.getPath(), () -> new BlockItem(block.get(), new Item.Properties())));
            PRODUCT_ITEMS.add(EOTPCore.ITEMS.registerSimpleItem(ResourceLocation.parse(def.result()).getPath()));
        } else {
            EXTERNAL_PLACEMENT.put(boardId, def);
        }
    }

    static CircuitPattern external(ItemStack stack) { return EXTERNAL_PLACEMENT.get(itemId(stack)); }
    static boolean isBoard(ItemStack stack) { return BOARDS.contains(itemId(stack)); }
    static boolean isSilicon(ItemStack stack) { return SILICON.contains(itemId(stack)); }
    static ResourceLocation itemId(ItemStack stack) { return BuiltInRegistries.ITEM.getKey(stack.getItem()); }
    static Item item(String id) { return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)); }
    static ItemStack mask(CircuitPattern pattern) { return MASKS.get(pattern.key()).toStack(); }
    static Component tr(String key, Object... args) {
        return Component.translatable("gui.eotp_core.engraving." + key, args);
    }
}
