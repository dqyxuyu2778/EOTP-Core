package dev.eotp.core.packaged.machines;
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
import java.util.*;

public final class PackagedMachinesContent {
    public record Entry(DeferredBlock<MachineCrafterBlock> block, DeferredItem<BlockItem> item) {}
    public static final Map<MachineKind,Entry> entries = new EnumMap<>(MachineKind.class);
    public static final Map<MachineKind,MachinePackageType> types = new EnumMap<>(MachineKind.class);
    static {
        for(var kind:MachineKind.values()){
            var block=EOTPCore.BLOCKS.register(kind.blockId(),()->new MachineCrafterBlock(kind));
            entries.put(kind,new Entry(block,EOTPCore.ITEMS.registerSimpleBlockItem(block)));
            types.put(kind,new MachinePackageType(kind));
        }
    }
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<MachineCrafterEntity>> ENTITY=EOTPCore.ENTITIES.register("packaged_machine",()->BlockEntityType.Builder.of(MachineCrafterEntity::new,entries.values().stream().map(e->e.block().get()).toArray(MachineCrafterBlock[]::new)).build(null));
    public static final DeferredHolder<MenuType<?>,MenuType<MachineCrafterMenu>> MENU=EOTPCore.MENUS.register("packaged_machine",PackagedAutoMenus.of(MachineCrafterMenu::new));
    public static void register(IEventBus bus){
        bus.addListener((FMLCommonSetupEvent event)->event.enqueueWork(()->types.values().forEach(PackagedAutoApi.instance()::registerRecipeType)));
        bus.addListener((RegisterCapabilitiesEvent event)->{
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,ENTITY.get(),MachineCrafterEntity::getItemHandler);
            event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK,ENTITY.get(),MachineCrafterEntity::getEnergyStorage);
            event.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,ENTITY.get(),(be,side)->be);
        });
    }
}
