package dev.eotp.core;
import dev.eotp.core.machine.*;
import appeng.api.AECapabilities;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.bus.api.IEventBus;
import java.util.*;
public final class MissionContent {
 public static final DeferredBlock<EnvironmentReformerBlock> REFORMER=EOTPCore.BLOCKS.register("environment_reformer",EnvironmentReformerBlock::new);
 public static final DeferredItem<BlockItem> REFORMER_ITEM=EOTPCore.ITEMS.registerSimpleBlockItem(REFORMER);
 public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<EnvironmentReformerEntity>> REFORMER_ENTITY=EOTPCore.ENTITIES.register("environment_reformer",()->BlockEntityType.Builder.of(EnvironmentReformerEntity::new,REFORMER.get()).build(null));
 public static final DeferredHolder<MenuType<?>,MenuType<CoreMachineMenu>> MACHINE_MENU=EOTPCore.MENUS.register("core_machine",()->appeng.menu.implementations.MenuTypeBuilder.<CoreMachineMenu,BlockEntity>create(CoreMachineMenu::new,BlockEntity.class).buildUnregistered(EOTPCore.id("core_machine")));
 public static void register(IEventBus bus){bus.addListener((RegisterCapabilitiesEvent event)->event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,REFORMER_ENTITY.get(),(be,side)->be));}
}
