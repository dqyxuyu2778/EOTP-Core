package dev.eotp.core.integration.stardust;

import hellfirepvp.astralsorcery.common.lumen.LumenDynamicColor;
import hellfirepvp.astralsorcery.common.util.data.ColorWrapper;

/** One tint source for lumen displays, the network and the resonance pulse. */
public final class StardustLumen extends LumenDynamicColor {
    public static final int TICKS = 80;
    private static final ColorWrapper[] RAMP = palette();
    public StardustLumen() { super(StardustLumen::at); }
    public static ColorWrapper at(long ticks) { return RAMP[Math.floorMod(ticks, TICKS)]; }
    private static ColorWrapper[] palette() {
        int[] keys = {0x2A74D2, 0x3A95EE, 0x52D4FF, 0x89E8FF, 0xE0FFFF, 0x93E7FF, 0x4BBEFD, 0x398DE7};
        ColorWrapper[] colors = new ColorWrapper[TICKS];
        for (int t=0; t<TICKS; t++) {
            int i=t/10, rgb=0;
            double u=(t%10)/10.0;
            if (i==0 || i==4) u=u*u*(2-u);
            if (i==3 || i==7) u=u+u*u*(1-u);
            for (int shift=0; shift<=16; shift+=8) {
                int a=(keys[i]>>shift)&255, b=(keys[(i+1)%keys.length]>>shift)&255;
                rgb |= ((int)Math.round(a+(b-a)*u))<<shift;
            }
            colors[t]=ColorWrapper.opaque(rgb);
        }
        return colors;
    }
}
