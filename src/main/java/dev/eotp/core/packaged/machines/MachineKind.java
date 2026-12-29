package dev.eotp.core.packaged.machines;

import net.minecraft.resources.ResourceLocation;

/** One native recipe family per dedicated PackagedAuto machine. */
public enum MachineKind {
    DIVINE("divine_infusion", "divinerpg:infusion_table", 2),
    SCROLL("scroll_forge", "irons_spellbooks:scroll_forge", 3),
    FUSION("mechanical_fusion", "cataclysm:weapon_infusion", 2),
    SHAKER("shaker", "kaleidoscope_tavern:shaker", 3),
    POUND("pounding", "northeast_china_delight:pounding", 16),
    GRILL("grill", "northeast_china_delight:grill", 5),
    ROCKET("rocket", "stellaris:rocket_station", 14);

    public final String id;
    public final ResourceLocation category;
    public final int slots;
    MachineKind(String id, String category, int slots) {
        this.id = id;
        this.category = ResourceLocation.parse(category);
        this.slots = slots;
    }
    public String blockId() { return "packaged_" + id + "_crafter"; }
}
