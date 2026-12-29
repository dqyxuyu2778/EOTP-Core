package dev.eotp.core.dimension.furniture;

public final class BoatFamilies {
    public static Object type_betterend_dragon_tree(int index, Class<?> type) { return PortBoats.parameter("betterend/dragon_tree", "betterend:betterend/basic/dragon_tree_planks", false, index); }
    public static Object type_betterend_end_lotus(int index, Class<?> type) { return PortBoats.parameter("betterend/end_lotus", "betterend:betterend/basic/end_lotus_planks", true, index); }
    public static Object type_betterend_helix_tree(int index, Class<?> type) { return PortBoats.parameter("betterend/helix_tree", "betterend:betterend/basic/helix_tree_planks", false, index); }
    public static Object type_betterend_jellyshroom(int index, Class<?> type) { return PortBoats.parameter("betterend/jellyshroom", "betterend:betterend/basic/jellyshroom_planks", false, index); }
    public static Object type_betterend_lacugrove(int index, Class<?> type) { return PortBoats.parameter("betterend/lacugrove", "betterend:betterend/basic/lacugrove_planks", false, index); }
    public static Object type_betterend_lucernia(int index, Class<?> type) { return PortBoats.parameter("betterend/lucernia", "betterend:betterend/basic/lucernia_planks", false, index); }
    public static Object type_betterend_mossy_glowshroom(int index, Class<?> type) { return PortBoats.parameter("betterend/mossy_glowshroom", "betterend:betterend/basic/mossy_glowshroom_planks", false, index); }
    public static Object type_betterend_pythadendron(int index, Class<?> type) { return PortBoats.parameter("betterend/pythadendron", "betterend:betterend/basic/pythadendron_planks", false, index); }
    public static Object type_betterend_tenanea(int index, Class<?> type) { return PortBoats.parameter("betterend/tenanea", "betterend:betterend/basic/tenanea_planks", false, index); }
    public static Object type_betterend_umbrella_tree(int index, Class<?> type) { return PortBoats.parameter("betterend/umbrella_tree", "betterend:betterend/basic/umbrella_tree_planks", false, index); }
    public static Object type_betternether_anchor_tree(int index, Class<?> type) { return PortBoats.parameter("betternether/anchor_tree", "betternether:betternether/basic/anchor_tree_planks", false, index); }
    public static Object type_betternether_crimson(int index, Class<?> type) { return PortBoats.parameter("betternether/crimson", "minecraft:crimson_planks", false, index); }
    public static Object type_betternether_gloomwood(int index, Class<?> type) { return PortBoats.parameter("betternether/gloomwood", "betternether:betternether/basic/gloomwood_planks", false, index); }
    public static Object type_betternether_mushroom_fir(int index, Class<?> type) { return PortBoats.parameter("betternether/mushroom_fir", "betternether:betternether/basic/mushroom_fir_planks", false, index); }
    public static Object type_betternether_nether_mushroom(int index, Class<?> type) { return PortBoats.parameter("betternether/nether_mushroom", "betternether:betternether/basic/nether_mushroom_planks", false, index); }
    public static Object type_betternether_nether_reed(int index, Class<?> type) { return PortBoats.parameter("betternether/nether_reed", "betternether:betternether/basic/nether_reed_planks", true, index); }
    public static Object type_betternether_nether_sakura(int index, Class<?> type) { return PortBoats.parameter("betternether/nether_sakura", "betternether:betternether/basic/nether_sakura_planks", false, index); }
    public static Object type_betternether_rubeus(int index, Class<?> type) { return PortBoats.parameter("betternether/rubeus", "betternether:betternether/basic/rubeus_planks", false, index); }
    public static Object type_betternether_stalagnate(int index, Class<?> type) { return PortBoats.parameter("betternether/stalagnate", "betternether:betternether/basic/stalagnate_planks", false, index); }
    public static Object type_betternether_warped(int index, Class<?> type) { return PortBoats.parameter("betternether/warped", "minecraft:warped_planks", false, index); }
    public static Object type_betternether_wart(int index, Class<?> type) { return PortBoats.parameter("betternether/wart", "betternether:betternether/basic/wart_planks", false, index); }
    public static Object type_betternether_willow(int index, Class<?> type) { return PortBoats.parameter("betternether/willow", "betternether:betternether/basic/willow_planks", false, index); }
    static void register() {
        PortBoats.family("betterend/dragon_tree", false);
        PortBoats.family("betterend/end_lotus", true);
        PortBoats.family("betterend/helix_tree", false);
        PortBoats.family("betterend/jellyshroom", false);
        PortBoats.family("betterend/lacugrove", false);
        PortBoats.family("betterend/lucernia", false);
        PortBoats.family("betterend/mossy_glowshroom", false);
        PortBoats.family("betterend/pythadendron", false);
        PortBoats.family("betterend/tenanea", false);
        PortBoats.family("betterend/umbrella_tree", false);
        PortBoats.family("betternether/anchor_tree", false);
        PortBoats.family("betternether/crimson", false);
        PortBoats.family("betternether/gloomwood", false);
        PortBoats.family("betternether/mushroom_fir", false);
        PortBoats.family("betternether/nether_mushroom", false);
        PortBoats.family("betternether/nether_reed", true);
        PortBoats.family("betternether/nether_sakura", false);
        PortBoats.family("betternether/rubeus", false);
        PortBoats.family("betternether/stalagnate", false);
        PortBoats.family("betternether/warped", false);
        PortBoats.family("betternether/wart", false);
        PortBoats.family("betternether/willow", false);
    }
}
