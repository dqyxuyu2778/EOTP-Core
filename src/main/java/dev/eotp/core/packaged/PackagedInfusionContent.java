package dev.eotp.core.packaged;
import dev.eotp.core.EOTPCore;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.registries.*;
import thelm.packagedauto.api.PackagedAutoApi;
import thelm.packagedauto.menu.PackagedAutoMenus;
public final class PackagedInfusionContent {
    public static final DeferredBlock<InfusionCrafterBlock> BLOCK=EOTPCore.BLOCKS.register("packaged_infusion_crafter",InfusionCrafterBlock::new);
    public static final DeferredItem<BlockItem> ITEM=EOTPCore.ITEMS.registerSimpleBlockItem(BLOCK);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<InfusionCrafterEntity>> ENTITY=EOTPCore.ENTITIES.register("packaged_infusion_crafter",()->BlockEntityType.Builder.of(InfusionCrafterEntity::new,BLOCK.get()).build(null));
    public static final DeferredHolder<MenuType<?>,MenuType<InfusionCrafterMenu>> MENU=EOTPCore.MENUS.register("packaged_infusion_crafter",PackagedAutoMenus.of(InfusionCrafterMenu::new));
    public static void register(IEventBus bus){
        bus.addListener((FMLCommonSetupEvent event)->event.enqueueWork(()->PackagedAutoApi.instance().registerRecipeType(InfusionPackageType.INSTANCE)));
        bus.addListener((RegisterCapabilitiesEvent event)->{
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,ENTITY.get(),InfusionCrafterEntity::getItemHandler);
            event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK,ENTITY.get(),InfusionCrafterEntity::getEnergyStorage);
            event.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,ENTITY.get(),(be,side)->be);
        });
    }
}
