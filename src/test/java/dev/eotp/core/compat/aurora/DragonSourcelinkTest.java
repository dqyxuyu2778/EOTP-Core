package dev.eotp.core.compat.aurora;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DragonSourcelinkTest {
    @Test void multipleStreamsShareFiftySourcePerTwentyTicks() {
        var pulse = new DragonSourcelink.Pulse();
        int stored = 0;
        for (int t=7; t<207; ++t) {
            for (int dragon=0; dragon<4; ++dragon) stored += pulse.onContact(t, 20000-stored);
            assertEquals(50 * (1 + (t-7)/20), stored);
        }
        assertEquals(500, stored);
        // No catch-up for time without hits.
        assertEquals(50, pulse.onContact(12000, 20000-stored));
    }

    @Test void unloadingCannotResetTheGateAndFullTankDoesNotPay() {
        var link=new DragonSourcelink.Pulse();
        assertEquals(0, link.onContact(11,0));
        assertEquals(14, link.onContact(12,14));
        var save = new CompoundTag();
        link.save(save);
        var loaded = new DragonSourcelink.Pulse();
        loaded.load(save);
        assertEquals(0, loaded.onContact(31,20000));
        assertEquals(50, loaded.onContact(32,20000));
        int stored=50;
        for(int t=33;t<9000;++t) stored+=loaded.onContact(t,20000-stored);
        assertEquals(20000,stored);
    }
}
