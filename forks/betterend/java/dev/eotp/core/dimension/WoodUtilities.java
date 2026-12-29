package dev.eotp.core.dimension;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import java.util.ArrayList;
import java.util.function.Function;
import java.util.function.Supplier;

final class WoodUtilities {
    private enum Kind {
        BARREL(Blocks.BARREL, BarrelBlock::new),
        COMPOSTER(Blocks.COMPOSTER, ComposterBlock::new),
        CRAFTING_TABLE(Blocks.CRAFTING_TABLE, PortWorkbench::new),
        LADDER(Blocks.LADDER, LadderBlock::new),
        CHISELED_BOOKSHELF(Blocks.CHISELED_BOOKSHELF, ChiseledBookShelfBlock::new);

        final Block base;
        final Function<BlockBehaviour.Properties, Block> factory;
        final ArrayList<Supplier<? extends Block>> blocks = new ArrayList<>();
        Kind(Block base, Function<BlockBehaviour.Properties,Block> factory) {
            this.base = base;
            this.factory = factory;
        }
        Block[] blocks() { return blocks.stream().map(Supplier::get).toArray(Block[]::new); }
    }
    private static void register(String id, Kind kind, boolean metallic) {
        var block = ForkContent.BLOCKS.register(id, () -> {
            var properties = BlockBehaviour.Properties.ofFullCopy(kind.base);
            if (metallic) properties.sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops();
            return kind.factory.apply(properties);
        });
        ForkContent.ITEMS.registerSimpleBlockItem(block);
        kind.blocks.add(block);
    }
    static void register(IEventBus bus) {
        register("edenring/auritis_barrel", Kind.BARREL, false);
        register("edenring/auritis_composter", Kind.COMPOSTER, false);
        register("edenring/auritis_crafting_table", Kind.CRAFTING_TABLE, false);
        register("edenring/auritis_ladder", Kind.LADDER, false);
        register("edenring/balloon_mushroom_barrel", Kind.BARREL, false);
        register("edenring/balloon_mushroom_composter", Kind.COMPOSTER, false);
        register("edenring/balloon_mushroom_crafting_table", Kind.CRAFTING_TABLE, false);
        register("edenring/balloon_mushroom_ladder", Kind.LADDER, false);
        register("edenring/brain_tree_barrel", Kind.BARREL, true);
        register("edenring/brain_tree_composter", Kind.COMPOSTER, true);
        register("edenring/brain_tree_crafting_table", Kind.CRAFTING_TABLE, true);
        register("edenring/brain_tree_ladder", Kind.LADDER, true);
        register("edenring/pulse_tree_barrel", Kind.BARREL, false);
        register("edenring/pulse_tree_composter", Kind.COMPOSTER, false);
        register("edenring/pulse_tree_crafting_table", Kind.CRAFTING_TABLE, false);
        register("edenring/pulse_tree_ladder", Kind.LADDER, false);
        register("betterend/dragon_tree_barrel", Kind.BARREL, false);
        register("betterend/dragon_tree_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betterend/dragon_tree_composter", Kind.COMPOSTER, false);
        register("betterend/dragon_tree_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betterend/dragon_tree_ladder", Kind.LADDER, false);
        register("betterend/end_lotus_barrel", Kind.BARREL, false);
        register("betterend/end_lotus_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betterend/end_lotus_composter", Kind.COMPOSTER, false);
        register("betterend/end_lotus_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betterend/end_lotus_ladder", Kind.LADDER, false);
        register("betterend/helix_tree_barrel", Kind.BARREL, false);
        register("betterend/helix_tree_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betterend/helix_tree_composter", Kind.COMPOSTER, false);
        register("betterend/helix_tree_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betterend/helix_tree_ladder", Kind.LADDER, false);
        register("betterend/jellyshroom_barrel", Kind.BARREL, false);
        register("betterend/jellyshroom_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betterend/jellyshroom_composter", Kind.COMPOSTER, false);
        register("betterend/jellyshroom_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betterend/lacugrove_barrel", Kind.BARREL, false);
        register("betterend/lacugrove_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betterend/lacugrove_composter", Kind.COMPOSTER, false);
        register("betterend/lacugrove_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betterend/lacugrove_ladder", Kind.LADDER, false);
        register("betterend/lucernia_barrel", Kind.BARREL, false);
        register("betterend/lucernia_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betterend/lucernia_composter", Kind.COMPOSTER, false);
        register("betterend/lucernia_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betterend/lucernia_ladder", Kind.LADDER, false);
        register("betterend/mossy_glowshroom_barrel", Kind.BARREL, false);
        register("betterend/mossy_glowshroom_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betterend/mossy_glowshroom_composter", Kind.COMPOSTER, false);
        register("betterend/mossy_glowshroom_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betterend/pythadendron_barrel", Kind.BARREL, false);
        register("betterend/pythadendron_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betterend/pythadendron_composter", Kind.COMPOSTER, false);
        register("betterend/pythadendron_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betterend/pythadendron_ladder", Kind.LADDER, false);
        register("betterend/tenanea_barrel", Kind.BARREL, false);
        register("betterend/tenanea_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betterend/tenanea_composter", Kind.COMPOSTER, false);
        register("betterend/tenanea_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betterend/tenanea_ladder", Kind.LADDER, false);
        register("betterend/umbrella_tree_barrel", Kind.BARREL, false);
        register("betterend/umbrella_tree_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betterend/umbrella_tree_composter", Kind.COMPOSTER, false);
        register("betterend/umbrella_tree_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betterend/umbrella_tree_ladder", Kind.LADDER, false);
        register("betternether/anchor_tree_barrel", Kind.BARREL, false);
        register("betternether/anchor_tree_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betternether/anchor_tree_composter", Kind.COMPOSTER, false);
        register("betternether/anchor_tree_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/anchor_tree_ladder", Kind.LADDER, false);
        register("betternether/crimson_barrel", Kind.BARREL, false);
        register("betternether/crimson_composter", Kind.COMPOSTER, false);
        register("betternether/crimson_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/crimson_ladder", Kind.LADDER, false);
        register("betternether/gloomwood_barrel", Kind.BARREL, false);
        register("betternether/gloomwood_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betternether/gloomwood_composter", Kind.COMPOSTER, false);
        register("betternether/gloomwood_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/gloomwood_dark_barrel", Kind.BARREL, false);
        register("betternether/gloomwood_dark_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betternether/gloomwood_dark_composter", Kind.COMPOSTER, false);
        register("betternether/gloomwood_dark_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/gloomwood_dark_ladder", Kind.LADDER, false);
        register("betternether/gloomwood_ladder", Kind.LADDER, false);
        register("betternether/mushroom_fir_barrel", Kind.BARREL, false);
        register("betternether/mushroom_fir_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betternether/mushroom_fir_composter", Kind.COMPOSTER, false);
        register("betternether/mushroom_fir_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/mushroom_fir_ladder", Kind.LADDER, false);
        register("betternether/nether_mushroom_barrel", Kind.BARREL, false);
        register("betternether/nether_mushroom_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betternether/nether_mushroom_composter", Kind.COMPOSTER, false);
        register("betternether/nether_mushroom_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/nether_mushroom_ladder", Kind.LADDER, false);
        register("betternether/nether_reed_barrel", Kind.BARREL, false);
        register("betternether/nether_reed_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betternether/nether_reed_composter", Kind.COMPOSTER, false);
        register("betternether/nether_reed_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/nether_reed_ladder", Kind.LADDER, false);
        register("betternether/nether_sakura_barrel", Kind.BARREL, false);
        register("betternether/nether_sakura_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betternether/nether_sakura_composter", Kind.COMPOSTER, false);
        register("betternether/nether_sakura_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/nether_sakura_ladder", Kind.LADDER, false);
        register("betternether/rubeus_barrel", Kind.BARREL, false);
        register("betternether/rubeus_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betternether/rubeus_composter", Kind.COMPOSTER, false);
        register("betternether/rubeus_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/rubeus_ladder", Kind.LADDER, false);
        register("betternether/stalagnate_barrel", Kind.BARREL, false);
        register("betternether/stalagnate_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betternether/stalagnate_composter", Kind.COMPOSTER, false);
        register("betternether/stalagnate_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/stalagnate_ladder", Kind.LADDER, false);
        register("betternether/warped_barrel", Kind.BARREL, false);
        register("betternether/warped_composter", Kind.COMPOSTER, false);
        register("betternether/warped_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/warped_ladder", Kind.LADDER, false);
        register("betternether/wart_barrel", Kind.BARREL, false);
        register("betternether/wart_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betternether/wart_composter", Kind.COMPOSTER, false);
        register("betternether/wart_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/wart_ladder", Kind.LADDER, false);
        register("betternether/willow_barrel", Kind.BARREL, false);
        register("betternether/willow_chiseled_bookshelf", Kind.CHISELED_BOOKSHELF, false);
        register("betternether/willow_composter", Kind.COMPOSTER, false);
        register("betternether/willow_crafting_table", Kind.CRAFTING_TABLE, false);
        register("betternether/willow_ladder", Kind.LADDER, false);
        bus.addListener(WoodUtilities::blockEntities);
    }
    private static void blockEntities(BlockEntityTypeAddBlocksEvent event) {
        event.modify(BlockEntityType.BARREL, Kind.BARREL.blocks());
        event.modify(BlockEntityType.CHISELED_BOOKSHELF, Kind.CHISELED_BOOKSHELF.blocks());
    }
}
