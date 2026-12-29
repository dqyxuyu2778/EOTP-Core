package dev.eotp.core.compat.essentiaarray;

import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** The port owns these amounts even while its array is unformed or disconnected. */
final class AspectInventory {
    private final long capacity;
    private final int typeLimit;
    private final NavigableMap<ResourceLocation,Long> amounts = new TreeMap<>();
    private long total;

    AspectInventory(long capacity,int typeLimit){this.capacity=capacity;this.typeLimit=typeLimit;}
    int types(){return amounts.size();}
    Set<ResourceLocation> keys(){return Collections.unmodifiableSet(amounts.navigableKeySet());}
    void forEach(BiConsumer<ResourceLocation,Long> action){amounts.forEach(action);}
    long insert(ResourceLocation key,long amount,boolean commit){
        if(amount<=0 || (!amounts.containsKey(key)&&types()>=typeLimit))return 0;
        long accepted=Math.min(amount,capacity-total);
        if(commit&&accepted>0){
            amounts.merge(key,accepted,Long::sum);
            total+=accepted;
        }
        return accepted;
    }
    long extract(ResourceLocation key,long amount,boolean commit){
        if(amount<=0)return 0;
        long previous=amounts.getOrDefault(key,0L),taken=Math.min(previous,amount);
        if(commit&&taken>0){
            if(taken==previous)amounts.remove(key);else amounts.put(key,previous-taken);
            total-=taken;
        }
        return taken;
    }
    CompoundTag save(){
        var tag=new CompoundTag();amounts.forEach((id,v)->tag.putLong(id.toString(),v));return tag;
    }
    void load(CompoundTag tag){
        amounts.clear();total=0;
        for(String key:tag.getAllKeys()){
            // Removed element entries must not reserve capacity or a type slot in older ports.
            if (key.startsWith("eotp_core:arcane_key/element/")) continue;
            var id=ResourceLocation.tryParse(key);
            if(id!=null)insert(id,tag.getLong(key),true);
        }
    }
}
