package dev.eotp.core.dimension;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class ForkContent {
    public static final String END="betterend", NETHER="betternether", EDEN="edenring";
    public static final List<String> MODS=List.of(END,NETHER,EDEN);
    public static String owner(String path) {
        for (String segment:path.split("/")) {
            if(segment.equals("betterend")) return END;
            if(segment.equals("betternether")) return NETHER;
            if(segment.equals("edenring")) return EDEN;
        }
        if(path.equals("eden_islands") || path.equals("eden_biomes")) return EDEN;
        if(path.startsWith("gloomwisp_drops") || path.startsWith("grow_large_")) return NETHER;
        return END;
    }
    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(owner(path),path); }
    public static String basicPath(String path) {
        for (String ns:MODS) {
            String prefix=ns+"/";
            if (path.startsWith(prefix)) return prefix+"basic/"+path.substring(prefix.length());
        }
        throw new IllegalArgumentException(path);
    }
    public static ResourceLocation basic(String path) { return id(basicPath(path)); }
    public static boolean owns(ResourceLocation id) {return MODS.contains(id.getNamespace());}
    private static <T> Map<String,T> byMod(java.util.function.Function<String,T> factory) {
        return Map.of(END,factory.apply(END),NETHER,factory.apply(NETHER),EDEN,factory.apply(EDEN));
    }
    public static final class RegistryGroup<T> {
        private final Map<String,DeferredRegister<T>> registers;
        private RegistryGroup(ResourceKey<? extends Registry<T>> key) {
            registers=byMod(ns->DeferredRegister.create(key,ns));
        }
        public <I extends T> DeferredHolder<T,I> register(String name,Supplier<? extends I> supplier) {
            return registers.get(owner(name)).register(name,supplier);
        }
        public void register(IEventBus bus){for(String ns:MODS)registers.get(ns).register(bus);}
    }
    public static <T> RegistryGroup<T> create(ResourceKey<? extends Registry<T>> key) {return new RegistryGroup<>(key);}
    public static final class ForkBlocks {
        private final Map<String,DeferredRegister.Blocks> registers=byMod(DeferredRegister::createBlocks);
        public <B extends Block> DeferredBlock<B> register(String name,Supplier<? extends B> factory){
            return registers.get(owner(name)).register(name,factory);
        }
    }
    public static final class ForkItems {
        private final Map<String,DeferredRegister.Items> registers=byMod(DeferredRegister::createItems);
        public <I extends Item> DeferredItem<I> register(String name,Supplier<? extends I> factory) {
            return registers.get(owner(name)).register(name,factory);
        }
        public DeferredItem<BlockItem> registerSimpleBlockItem(DeferredBlock<? extends Block> block){
            return registerSimpleBlockItem(block,new Item.Properties());
        }
        public DeferredItem<BlockItem> registerSimpleBlockItem(DeferredBlock<? extends Block> block,Item.Properties props){
            return registers.get(block.getId().getNamespace()).registerSimpleBlockItem(block,props);
        }
    }
    public static final ForkBlocks BLOCKS=new ForkBlocks();
    public static final ForkItems ITEMS=new ForkItems();
    public static final RegistryGroup<BlockEntityType<?>> ENTITIES=create(Registries.BLOCK_ENTITY_TYPE);
    public static void attach(IEventBus bus,String ns) {
        BLOCKS.registers.get(ns).register(bus); ITEMS.registers.get(ns).register(bus); ENTITIES.registers.get(ns).register(bus);
    }
}
