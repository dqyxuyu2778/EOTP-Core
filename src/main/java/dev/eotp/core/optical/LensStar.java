package dev.eotp.core.optical;

import java.util.*;
import net.minecraft.resources.ResourceLocation;

/** Stable order on the P2P wire and in the 1.21.1 model override table. */
public enum LensStar {
    AEVITAS("生息", 0x60F59D),
    ARMARA("甲御", 0x69AEFF),
    DISCIDIA("攻烈", 0xFF4560),
    EVORSIO("摧灭", 0xFF9653),
    VICIO("动势", 0x50F4F8),
    LUCERNA("圣芒", 0xFFF2AC),
    MINERALIS("晶金", 0xFFCB43),
    HOROLOGIUM("时钟", 0xD797FF),
    OCTANS("南极", 0x6C80FF),
    BOOTES("牧夫", 0x88E3FF),
    FORNAX("天炉", 0xFF6634),
    PELOTRIO("唤生", 0xF17AFF);

    public static final List<LensStar> ALL = List.of(values());
    public static final int MASK = (1 << ALL.size()) - 1;
    private static final Map<String,LensStar> BY_ATTRIBUTE = new HashMap<>();
    private static final Map<ResourceLocation,LensStar> BY_STAR = new HashMap<>();
    static {
        for (LensStar s : ALL) {
            BY_ATTRIBUTE.put(s.lens.attribute(), s);
            BY_STAR.put(s.key, s);
        }
    }
    private final ResourceLocation key;
    private final LensCatalog.Lens lens;
    LensStar(String name, int color) {
        String path = name().toLowerCase(Locale.ROOT);
        key = ResourceLocation.fromNamespaceAndPath("astralsorcery", path);
        lens = new LensCatalog.Lens("constellation_lens", "eotp_core:star_" + path, color, List.of(color),
                name + "透镜", name().charAt(0) + path.substring(1) + " Lens", "eotp_core:item/constellation/" + path);
    }
    public ResourceLocation key() { return key; }
    public LensCatalog.Lens lens() { return lens; }
    public int bit() { return 1 << ordinal(); }
    public float modelKey() { return (ordinal() + 1) / 16f; }
    public static LensStar ofKey(ResourceLocation key) { return BY_STAR.get(key); }
    public static LensStar ofAttribute(String attribute) { return BY_ATTRIBUTE.get(attribute); }
}
