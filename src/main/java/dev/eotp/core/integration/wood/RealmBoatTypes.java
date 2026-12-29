package dev.eotp.core.integration.wood;

import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/** NeoForge loads these parameters before mod construction. Never bind registry contents here. */
public final class RealmBoatTypes {
    private RealmBoatTypes() {}

    private static Object parameter(String key, int index) {
        var id = ResourceLocation.fromNamespaceAndPath("eotp_core", key);
        return switch (index) {
            case 0 -> (Supplier<Block>) () -> BuiltInRegistries.BLOCK.get(id.withSuffix("_planks"));
            case 1 -> id.toString();
            case 2 -> (Supplier<Item>) () -> BuiltInRegistries.ITEM.get(id.withSuffix("_boat"));
            case 3 -> (Supplier<Item>) () -> BuiltInRegistries.ITEM.get(id.withSuffix("_chest_boat"));
            case 4 -> (Supplier<Item>) () -> Items.STICK;
            case 5 -> false;
            default -> throw new IllegalArgumentException("Unexpected Boat.Type argument " + index);
        };
    }

    public static Object soda_cola(int index, Class<?> type) { return parameter("soda_cola", index); }

    public static Object soda_sprite(int index, Class<?> type) { return parameter("soda_sprite", index); }

    public static Object soda_fanta(int index, Class<?> type) { return parameter("soda_fanta", index); }

    public static Object soda_ramune(int index, Class<?> type) { return parameter("soda_ramune", index); }

    public static Object soda_cream(int index, Class<?> type) { return parameter("soda_cream", index); }

    public static Object soda_jianlibao(int index, Class<?> type) { return parameter("soda_jianlibao", index); }

    public static Object soda_arctic(int index, Class<?> type) { return parameter("soda_arctic", index); }

    public static Object soda_dew(int index, Class<?> type) { return parameter("soda_dew", index); }

    public static Object soda_kvass(int index, Class<?> type) { return parameter("soda_kvass", index); }

    public static Object fruit_wild_berry(int index, Class<?> type) { return parameter("fruit_wild_berry", index); }

    public static Object fruit_wild_apple(int index, Class<?> type) { return parameter("fruit_wild_apple", index); }

    public static Object fruit_wild_peach(int index, Class<?> type) { return parameter("fruit_wild_peach", index); }

    public static Object fruit_wild_hawthorn(int index, Class<?> type) { return parameter("fruit_wild_hawthorn", index); }

    public static Object fruit_wild_grape(int index, Class<?> type) { return parameter("fruit_wild_grape", index); }

    public static Object fruit_wild_citrus(int index, Class<?> type) { return parameter("fruit_wild_citrus", index); }
}
