package dev.eotp.core.integration.behemoth;

import dev.eotp.core.EOTPCore;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/** Immutable definitions. The two existing Cataclysm integrations own the entity types. */
record SmallDungeon(String template, String boss, int height) {
    static final SmallDungeon IGNIS = new SmallDungeon("fiery_iron_dungeon", "fiery_iron_ignis", 12);
    static final SmallDungeon AURORA = new SmallDungeon("aurora_dungeon", "aurora_maledictus", 19);
    private static final List<String> MATERIALS = List.of("bricks", "cut_stone", "carved_stone", "lamp");
    private static final BlockPos ENTRY = new BlockPos(8, 0, 16);
    private static final BlockPos ARENA = new BlockPos(8, 1, 8);

    static void register(IEventBus bus) {
        for (SmallDungeon dungeon : List.of(IGNIS, AURORA)) {
            // Keep the decorative blocks and their saves independent of the optional boss mod.
            var items = MATERIALS.stream().map(suffix -> {
                int light = switch (suffix) {
                    case "lamp" -> 13;
                    case "carved_stone" -> 3;
                    default -> 0;
                };
                var block = EOTPCore.BLOCKS.register(dungeon.template + "_" + suffix,
                        () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS)
                                .requiresCorrectToolForDrops().lightLevel(state -> light)));
                return EOTPCore.ITEMS.registerSimpleBlockItem(block);
            }).toList();
            bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
                if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS)
                    items.forEach(item -> event.accept(item.get()));
            });
            if (!ModList.get().isLoaded("cataclysm")) continue;
            var stone = EOTPCore.ITEMS.register(dungeon.template + "_stone",
                    () -> new HymnDungeonStone(new Item.Properties().stacksTo(16), dungeon));
            bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
                if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(stone.get());
            });
        }
    }

    DungeonSite site(BlockPos clicked, Direction forward) {
        return DungeonSite.orient(clicked, forward, Direction.NORTH, ENTRY, ARENA);
    }

    // Validate the resolved template, including datapack overrides. No air clearing, entities,
    // block entities, random alternate palettes or out-of-bounds blocks are permitted.
    Set<BlockPos> footprint(CompoundTag data) {
        var size = data.getList("size", Tag.TAG_INT);
        if (size.size() != 3 || size.getInt(0) != 17 || size.getInt(1) != height || size.getInt(2) != 17
                || data.contains("palettes") || !data.getList("entities", Tag.TAG_COMPOUND).isEmpty())
            return Set.of();
        var palette = data.getList("palette", Tag.TAG_COMPOUND);
        var blocks = data.getList("blocks", Tag.TAG_COMPOUND);
        if (palette.isEmpty() || palette.size() > MATERIALS.size() || blocks.size() > 17 * 17 * height)
            return Set.of();
        for (int i = 0; i < palette.size(); i++) {
            String id = palette.getCompound(i).getString("Name");
            if (MATERIALS.stream().noneMatch(s -> id.equals(EOTPCore.MOD_ID + ":" + template + "_" + s)))
                return Set.of();
        }
        Set<BlockPos> occupied = new HashSet<>();
        for (int i = 0; i < blocks.size(); i++) {
            var block = blocks.getCompound(i);
            var p = block.getList("pos", Tag.TAG_INT);
            if (p.size() != 3 || block.contains("nbt") || !block.contains("state", Tag.TAG_INT)
                    || block.getInt("state") < 0 || block.getInt("state") >= palette.size()) return Set.of();
            int x = p.getInt(0), y = p.getInt(1), z = p.getInt(2);
            if (x < 0 || x >= 17 || y < 0 || y >= height || z < 0 || z >= 17
                    || !occupied.add(new BlockPos(x, y, z))) return Set.of();
        }
        // The whole boss base and a three-wide walk from the south door need a continuous floor.
        for (int x = 7; x <= 9; x++) for (int z = 7; z <= 16; z++) {
            if (!occupied.contains(new BlockPos(x, 0, z))) return Set.of();
            for (int y = 1; y <= (z <= 9 ? 4 : 3); y++)
                if (occupied.contains(new BlockPos(x, y, z))) return Set.of();
        }
        return occupied;
    }
}
