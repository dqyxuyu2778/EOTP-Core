package dev.eotp.core.optical;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FastColor;

/** The same explicit per-glyph colors survive item hover and Create's plainCopy and recoloring. */
public final class VeilOptics {
    public static final String ATTRIBUTE = "eotp_core:veil_nebula";
    public static final int CYAN = 0x49E0DB, ICE = 0xB6FFFD, PEACH = 0xFFC494, CORAL = 0xFF726F;
    private static final int[] STOPS = { CYAN, ICE, PEACH, CORAL };

    private VeilOptics() {}

    public static MutableComponent name() {
        String text = Component.translatableWithFallback("beam_attribute.eotp_core.veil_nebula", "Veil Nebula").getString();
        int[] chars = text.codePoints().toArray();
        var result = Component.empty();
        for (int i = 0; i < chars.length; i++) {
            float position = i * (STOPS.length - 1f) / Math.max(1, chars.length - 1);
            int index = Math.min((int)position, STOPS.length - 2);
            int color = FastColor.ARGB32.lerp(position - index, STOPS[index], STOPS[index + 1]) & 0xFFFFFF;
            result.append(Component.literal(Character.toString(chars[i])).withColor(color));
        }
        return result;
    }
}
