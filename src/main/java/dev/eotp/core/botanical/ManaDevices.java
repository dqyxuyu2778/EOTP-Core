package dev.eotp.core.botanical;

import dev.eotp.core.EOTPCore;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import velrondevs.botania.common.block.FloatingSpecialFlowerBlock;
import velrondevs.botania.common.item.block.SpecialFlowerBlockItem;
import velrondevs.botania.registry.BotaniaBlockEntities;
import velrondevs.botania.registry.BotaniaBlocks;

public final class ManaDevices {
    private ManaDevices() {}
    private static final DeferredItem<Item> UNDERWORLD = EOTPCore.ITEMS.registerSimpleItem("underworld_steel_ingot", new Item.Properties());
    private static final DeferredBlock<Block> STEEL = EOTPCore.BLOCKS.register("underworld_steel_block",
            () -> new Block(Properties.ofFullCopy(Blocks.IRON_BLOCK)));
    private static final DeferredItem<Item> ALUMINUM = EOTPCore.ITEMS.registerSimpleItem("mana_aluminum_ingot", new Item.Properties());
    static final DeferredBlock<BrinyBaronPoolBlock> POOL = EOTPCore.BLOCKS.register("briny_baron_mana_pool",
            () -> new BrinyBaronPoolBlock(Properties.ofFullCopy(BotaniaBlocks.fabulousPool)));
    static final DeferredBlock<UnderworldSpreaderBlock> SPREADER = EOTPCore.BLOCKS.register("underworld_mana_spreader",
            () -> new UnderworldSpreaderBlock(Properties.ofFullCopy(BotaniaBlocks.gaiaSpreader)));
    static final DeferredBlock<FloatingSpecialFlowerBlock> JELLY = EOTPCore.BLOCKS.register("floating_jelly_flower",
            () -> new FloatingSpecialFlowerBlock(BotaniaBlocks.FLOATING_PROPS,
                    () -> BotanicalContent.FLOWER_ENTITY.get()));
    static final DeferredItem<SpecialFlowerBlockItem> JELLY_ITEM = EOTPCore.ITEMS.register("floating_jelly_flower",
            () -> new SpecialFlowerBlockItem(JELLY.get(), new Item.Properties()));

    static void register(IEventBus bus) {
        EOTPCore.ITEMS.registerSimpleBlockItem(STEEL);
        EOTPCore.ITEMS.registerSimpleBlockItem(POOL);
        EOTPCore.ITEMS.registerSimpleBlockItem(SPREADER);
        bus.addListener((BlockEntityTypeAddBlocksEvent event) -> {
            event.modify(BotaniaBlockEntities.POOL, POOL.get());
            event.modify(BotaniaBlockEntities.SPREADER, SPREADER.get());
        });
        CreepEntropinnyum.register(bus);
        if (ModList.get().isLoaded("create_optical")) GammaFlowers.register();
        if (FMLEnvironment.dist == Dist.CLIENT) ManaDeviceClient.register(bus);
    }

    static void display(CreativeModeTab.Output output) {
        output.accept(UNDERWORLD.get());
        output.accept(STEEL.get());
        output.accept(POOL.get());
        output.accept(SPREADER.get());
        output.accept(ALUMINUM.get());
        output.accept(JELLY_ITEM.get());
        CreepEntropinnyum.display(output);
        if (ModList.get().isLoaded("create_optical")) GammaFlowers.display(output);
    }
}
