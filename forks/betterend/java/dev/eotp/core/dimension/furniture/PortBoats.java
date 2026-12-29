package dev.eotp.core.dimension.furniture;

import dev.eotp.core.dimension.ForkContent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.dispenser.BoatDispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/** Supplies native NeoForge boat types. Suppliers resolve only after both registries have loaded. */
public final class PortBoats {
    private record Vessel(Supplier<? extends Item> item, Boat.Type type, boolean cargo) {}
    private static final List<Vessel> DISPENSERS = new ArrayList<>();

    static Object parameter(String path, String plank, boolean raft, int index) {
        String hull = raft ? "_raft" : "_boat";
        return switch (index) {
            case 0 -> (Supplier<Block>) () -> BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(plank)).orElseThrow();
            case 1 -> ForkContent.id(path).toString();
            case 2, 3 -> (Supplier<Item>) () -> BuiltInRegistries.ITEM.getOptional(ForkContent.id(path+(index==3 ? "_chest" : "")+hull)).orElseThrow();
            case 4 -> (Supplier<Item>) () -> Items.STICK;
            case 5 -> raft;
            default -> throw new IllegalArgumentException("Unknown boat constructor parameter "+index);
        };
    }

    static void family(String path, boolean raft) {
        for (boolean chest : List.of(false,true)) {
            String name = path + (chest ? "_chest" : "") + (raft ? "_raft" : "_boat");
            var type = Boat.Type.byName(ForkContent.id(path).toString());
            if (type==Boat.Type.OAK) throw new IllegalStateException("Unregistered boat type "+path);
            var item = ForkContent.ITEMS.register(name, () -> new BoatItem(chest,type,new Item.Properties().stacksTo(1)));
            DISPENSERS.add(new Vessel(item,type,chest));
        }
    }
    public static void register(IEventBus bus) {
        BoatFamilies.register();
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            for (var vessel : DISPENSERS) DispenserBlock.registerBehavior(vessel.item().get(),new BoatDispenseItemBehavior(vessel.type(),vessel.cargo()));
        }));
    }
}
