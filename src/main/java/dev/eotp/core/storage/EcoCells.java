package dev.eotp.core.storage;
import dev.eotp.core.EOTPCore;
import appeng.api.stacks.AEKeyType;
import cn.dancingsnow.neoecoae.api.ECOTier;
import cn.dancingsnow.neoecoae.api.storage.ECOCellType;
import cn.dancingsnow.neoecoae.all.NERegistries;
import cn.dancingsnow.neoecoae.items.ECOStorageCellItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;
public final class EcoCells {
    public static void register(IEventBus bus){
        var types=DeferredRegister.create(NERegistries.Keys.CELL_TYPE,EOTPCore.MOD_ID);
        add(types,"biome",()->BiomeKeyType.INSTANCE,315);
        add(types,"eu",()->EUKeyType.INSTANCE,EUKey.VALUES.size());
        // Suppliers resolve after the original mods finish registering their own key types.
        add(types,"lumen",()->com.appliedastralsorcery.lumen.LumenKeyType.INSTANCE,25);
        add(types,"essentia",()->thaumicenergistics_ce.integration.ae2.AEssentiaKeyType.INSTANCE,315);
        if(net.neoforged.fml.ModList.get().isLoaded("embers"))add(types,"ember",()->dev.eotp.core.compat.emberae.EmberKeyType.INSTANCE,1);
        types.register(bus);
    }
    private static void add(DeferredRegister<ECOCellType> types,String name,Supplier<AEKeyType> key,int typeCount){
        var type=types.register(name,()->new ECOCellType(Component.translatable("eotp_core.type."+name),typeCount));
        for(var tier:ECOTier.values()){
            String id="eco_"+name+"_cell_"+(tier.getStorageTotalBytes()/(1024*1024))+"m";
            EOTPCore.CELLS.put(id,EOTPCore.ITEMS.register(id,()->new ECOStorageCellItem(new Item.Properties().stacksTo(1),tier,key,type)));
        }
    }
}
