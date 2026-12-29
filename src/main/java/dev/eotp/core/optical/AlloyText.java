package dev.eotp.core.optical;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class AlloyText {
    private static final int[] STOPS = {0xcdff73,0x71ff91,0x4de3d9,0x9cd8ff};

    public static MutableComponent name() {
        String label=Component.translatableWithFallback("beam_attribute.eotp_core.irradiant_mana_uranium",
                "Irradiant–Mana Uranium Alloy").getString();
        var result=Component.empty();
        int[] chars=label.codePoints().toArray();
        for (int i=0; i<chars.length; i++) {
            double u=(double)i*(STOPS.length-1)/Math.max(1,chars.length-1);
            int index=Math.min(STOPS.length-2,(int)u);
            int rgb=0;
            for (int shift=0; shift<24; shift+=8) {
                int from=STOPS[index]>>shift&255, to=STOPS[index+1]>>shift&255;
                rgb|=(int)Math.round(from+(to-from)*(u-index))<<shift;
            }
            result.append(Component.literal(Character.toString(chars[i])).withColor(rgb));
        }
        return result;
    }
    private AlloyText() {}
}
