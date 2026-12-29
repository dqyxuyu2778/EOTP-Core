package dev.eotp.core.compat.essentiaarray;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class AspectInventoryTest {
    private static ResourceLocation key(int i){return ResourceLocation.fromNamespaceAndPath("test","element_"+i);}
    @Test void fullStorageAcrossTypesAndSimulation(){
        for(long cap:new long[]{64_000_000L,Integer.MAX_VALUE}){
            var inv=new AspectInventory(cap,8);
            assertEquals(12,inv.insert(key(0),12,false));
            assertTrue(inv.keys().isEmpty());
            inv.insert(key(0),12,true);
            assertEquals(cap-12,inv.insert(key(1),Long.MAX_VALUE,true));
            assertEquals(0,inv.insert(key(2),1,true));
            assertEquals(12,inv.extract(key(0),Long.MAX_VALUE,false));
            var saved=new AspectInventory(cap,8);saved.load(inv.save());
            assertEquals(inv.save(),saved.save());
            assertEquals(12,saved.extract(key(0),Long.MAX_VALUE,true));
            assertEquals(12,saved.insert(key(2),13,true));
        }
    }
    @Test void loadingRetiredElementFreesCapacity() {
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putLong("eotp_core:arcane_key/element/elementalcraft/water", 100);
        tag.putLong(key(1).toString(), 20);
        var inventory = new AspectInventory(100, 2);
        inventory.load(tag);
        assertEquals(1, inventory.types());
        assertEquals(20, inventory.extract(key(1), 100, false));
        assertEquals(80, inventory.insert(key(2), 100, true));
    }
    @Test void typeSlotReopensOnlyOnLastUnit(){
        for(int limit:new int[]{128,1024}){
            var inv=new AspectInventory(64_000_000L,limit);
            for(int i=0;i<limit;i++)assertEquals(1,inv.insert(key(i),1,true));
            assertEquals(0,inv.insert(key(limit),1,false));assertEquals(0,inv.insert(key(limit),1,true));
            assertEquals(2,inv.insert(key(0),2,true));inv.extract(key(0),2,true);
            assertEquals(limit,inv.types());inv.extract(key(0),1,true);assertEquals(limit-1,inv.types());
            assertEquals(1,inv.insert(key(limit),1,true));
        }
    }
}
