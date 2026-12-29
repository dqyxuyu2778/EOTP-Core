package dev.eotp.core.compat.aurora.client;

import dev.eotp.core.compat.aurora.NearbyProduction;
import java.util.List;

/** A searchable JEI recipe per link. All coordinates are in logical GUI pixels. */
enum SourcelinkPage {
    AGRONOMIC("ars_nouveau:agronomic", 0, 0xaada62, Role.SCENE,
            "minecraft:wheat", "minecraft:oak_sapling", "ars_nouveau:sourceberry_bush", "ars_nouveau:red_archwood_sapling"),
    VITALIC("ars_nouveau:vitalic", 0, 0xfd6178, Role.SCENE),
    ALCHEMICAL("ars_nouveau:alchemical", 0, 0xe473ff, Role.SCENE, "ars_nouveau:potion_jar"),
    MYCELIAL("ars_nouveau:mycelial", 0, 0xad5942, Role.FOOD,
            "minecraft:apple", "minecraft:carrot", "minecraft:bread", "minecraft:baked_potato",
            "ars_nouveau:source_berry_pie", "ars_nouveau:source_berry_roll"),
    VOLCANIC("ars_nouveau:volcanic", 0, 0xf8652a, Role.FUEL),
    AMBROSIUM("eotp_core:ambrosium", 0, 0xffbd35, Role.ALTAR_FUEL),
    AURORIAN("eotp_core:aurorian", 10, 0x35dbcd, Role.SCENE),
    DISTILLATION("eotp_core:distillation", NearbyProduction.AMOUNT, 0x709bd4, Role.TOWERS),
    DRAGON("eotp_core:dragon_breath", 50, 0xbb3946, Role.FIRE),
    BUBBLE("eotp_core:bubble", 20, 0xf553ad, Role.LIQUID, "kubejs:sourceberry_soda"),
    FERMENTATION("eotp_core:fermentation", NearbyProduction.AMOUNT, 0xde7634, Role.BARREL, "kaleidoscope_tavern:barrel"),
    CELEBRATION("eotp_core:celebration", dev.eotp.core.compat.aurora.CelebrationPulse.YIELD, 0xffbd43,
            Role.FIREWORK, "botania:lens_firework"),
    RADIATION("eotp_core:radiation", dev.eotp.core.compat.aurora.ChunkRadiation.YIELD, 0xaff542, Role.SCENE);

    enum Role { SCENE, FOOD, FUEL, ALTAR_FUEL, TOWERS, FIRE, LIQUID, BARREL, FIREWORK }
    static final int WIDTH = 166, LINK_X = 84, INPUT_X = 5, OUTPUT_X = 146, LINK_SIZE = 30;
    final String id;
    final int amount, tint;
    final Role role;
    final List<String> ids;

    SourcelinkPage(String name, int amount, int tint, Role role, String... ids) {
        this.id = name + "_sourcelink";
        this.amount = amount; // Variable yields must never be shown as one unit.
        this.tint = tint;
        this.role = role;
        this.ids = List.of(ids);
    }

    String key() { return id.substring(id.indexOf(':') + 1, id.length() - "_sourcelink".length()); }
    boolean ponder() { return role == Role.SCENE || role == Role.FOOD || role == Role.FIREWORK; }
    boolean carousel() { return role == Role.FUEL || role == Role.ALTAR_FUEL || role == Role.TOWERS || role == Role.BARREL; }

    // JEI 19: window margins 58/76, 32 header + 8 gutter, 8 border per recipe, 4 between rows.
    // Only this category adapts, without modifying the global layout or paging settings.
    static int rowHeight(int screen, boolean centered, int maximum) {
        int window = Math.min(maximum, Math.max(175, screen - (centered ? 76 : 58)));
        return Math.max(LINK_SIZE, (window - 40 - 2 * 4) / 3 - 8);
    }
}
