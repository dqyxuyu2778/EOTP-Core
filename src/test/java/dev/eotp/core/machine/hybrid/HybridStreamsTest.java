package dev.eotp.core.machine.hybrid;

import dev.eotp.core.compat.aurora.SpecialSource;
import java.util.HashSet;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HybridStreamsTest {
    @Test void silentOnFailedDebitsAndAlreadyRenderedAspects() {
        var fe = new HybridCost(HybridCost.Kind.FE, Optional.empty(), 200);
        var aspect = new HybridCost(HybridCost.Kind.ASPECT, Optional.of(ResourceLocation.parse("thaumaturge:aer")), 1);
        // Neither branch may even touch a provider or the client/server effect system.
        HybridStreams.transfer(null, null, null, fe, 0, 200, 4);
        HybridStreams.transfer(null, null, null, aspect, 1, 1, 4);
    }

    @Test void barsAndSourceTypesStayDistinct() {
        var colors = new HashSet<Integer>();
        for (var kind : HybridCost.Kind.values()) {
            if (!kind.energyBar()) continue;
            var cost = new HybridCost(kind, Optional.empty(), 1);
            int color = HybridStreams.color(cost, 0);
            assertEquals(kind.barColor(), color);
            assertTrue(color > 0 && color <= 0xffffff && colors.add(color));
        }
        assertEquals(5, colors.size());
        for (var source : SpecialSource.values()) {
            var cost = new HybridCost(HybridCost.Kind.SOURCE, Optional.of(source.id), 1);
            int color = HybridStreams.color(cost, 0);
            assertTrue(color > 0 && color <= 0xffffff && colors.add(color), source.name());
        }
        var normal = new HybridCost(HybridCost.Kind.SOURCE, Optional.of(ResourceLocation.parse("ars_nouveau:source")), 1);
        assertTrue(colors.add(HybridStreams.color(normal, 0)));
    }
}
