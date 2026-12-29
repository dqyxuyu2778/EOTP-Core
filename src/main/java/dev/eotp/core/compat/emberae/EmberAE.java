package dev.eotp.core.compat.emberae;
import appeng.api.behaviors.GenericSlotCapacities;
import appeng.core.definitions.AEBlockEntities;
import appeng.parts.misc.InterfacePart;
import com.rekindled.embers.api.capabilities.EmbersCapabilities;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.storage.CoreCellItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
public final class EmberAE {
    private EmberAE(){}
    public static void register(IEventBus bus){
        EOTPCore.KEY_TYPES.register("ember",()->EmberKeyType.INSTANCE);
        for(int kib:new int[]{1,4,16,64,256,1024,4096,16384,65536,262144}){
            String id="ember_cell_"+(kib<1024?kib+"k":kib/1024+"m");
            EOTPCore.CELLS.put(id,EOTPCore.ITEMS.register(id,()->new CoreCellItem(kib,EmberKeyType.INSTANCE,1)));
        }
        bus.addListener((FMLCommonSetupEvent e)->e.enqueueWork(()->GenericSlotCapacities.register(EmberKeyType.INSTANCE,EmberAmounts.INTERFACE_CAPACITY)));
        bus.addListener((RegisterCapabilitiesEvent e)->{
            e.registerBlockEntity(EmbersCapabilities.EMBER_BLOCK_CAPABILITY,AEBlockEntities.INTERFACE.get(),(be,side)->new EmberInterfaceStorage(be.getInterfaceLogic()));
            e.registerBlockEntity(EmbersCapabilities.EMBER_BLOCK_CAPABILITY,AEBlockEntities.CABLE_BUS.get(),(be,side)->{
                if(side!=null&&be.getPart(side) instanceof InterfacePart part&&part.getClass()==InterfacePart.class)return new EmberInterfaceStorage(part.getInterfaceLogic());
                return null;
            });
        });
    }
}
