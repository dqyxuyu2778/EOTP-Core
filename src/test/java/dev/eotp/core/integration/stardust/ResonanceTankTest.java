package dev.eotp.core.integration.stardust;

import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.lib.LumenAS;
import hellfirepvp.astralsorcery.common.lumen.Lumen;
import hellfirepvp.astralsorcery.common.lumen.ILumenHandler;
import hellfirepvp.astralsorcery.common.util.data.ColorWrapper;
import net.minecraft.core.Registry;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import hellfirepvp.astralsorcery.common.lumen.LumenStack;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ResonanceTankTest {
    private static StardustLumen star;
    @BeforeAll @SuppressWarnings({"unchecked", "deprecation"})
    static void bootstrap() {
        if (LoadingModList.get() == null) LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // A unit-test JVM has no mod event bus. Publish the real custom registry and bind its
        // sentinel so LumenStack's native empty-stack check follows the exact production path.
        var roots = (MappedRegistry<Registry<?>>)(MappedRegistry<?>) BuiltInRegistries.REGISTRY;
        var lumens = (MappedRegistry<Lumen>) RegistriesAS.REGISTRY_LUMEN;
        var key = RegistriesAS.KEY_LUMEN.location();
        if (!roots.containsKey(key)) {
            roots.unfreeze();
            try { Registry.register(roots, key, lumens); } finally { roots.freeze(); }
        }
        var id = ResourceLocation.parse("eotp_core:stardust_lumen");
        var none = ResourceLocation.parse("astralsorcery:none");
        lumens.unfreeze();
        try {
            if (!lumens.containsKey(none)) Registry.register(lumens, none, new Lumen(ColorWrapper.opaque(0)));
            if (!lumens.containsKey(id)) Registry.register(lumens, id, new StardustLumen());
        } finally { lumens.freeze(); }
        assertSame(lumens.get(none), LumenAS.NONE.get());
        star = (StardustLumen) lumens.get(id);
    }

    @Test void nativeHandlerIsExtractOnlyAndKeptAcrossReload() {
        var kind = star;
        var changes = new AtomicInteger();
        var tank = new ResonanceTank(kind,changes::incrementAndGet);
        assertEquals(4000,tank.output.getCapacity(kind));
        assertTrue(tank.roomFor(100));
        assertEquals(0,tank.output.fill(LumenStack.of(kind,100),ILumenHandler.Action.EXECUTE));
        assertEquals(0,changes.get());
        assertTrue(tank.deposit(100));
        assertEquals(1,changes.get());
        assertEquals(64,tank.output.drain(kind,64,ILumenHandler.Action.SIMULATE).getAmount());
        assertEquals(100,tank.amount());
        assertEquals(1,changes.get());
        assertEquals(64,tank.output.drain(kind,64,ILumenHandler.Action.EXECUTE).getAmount());
        assertEquals(36,tank.amount());
        assertEquals(2,changes.get());
        var loaded = new ResonanceTank(kind,changes::incrementAndGet);
        loaded.restore(tank.amount());
        assertEquals(36,loaded.output.drain(kind,100,ILumenHandler.Action.EXECUTE).getAmount());
        assertEquals(0,loaded.amount());
        assertEquals(0,loaded.output.drain(kind,100,ILumenHandler.Action.EXECUTE).getAmount());
        assertTrue(loaded.deposit(100));
        assertEquals(100,loaded.amount());
    }

    @Test void exactAndOversizedDrainsNeverDuplicateLumen() {
        var changed = new AtomicInteger();
        var tank = new ResonanceTank(star, changed::incrementAndGet);
        for (int n = 1; n <= 4000; n++) {
            tank.restore(n);
            assertEquals(n, tank.output.drain(star,n+1,ILumenHandler.Action.SIMULATE).getAmount());
            assertEquals(n, tank.amount());
            assertEquals(n, tank.output.drain(star,n+(n%2),ILumenHandler.Action.EXECUTE).getAmount());
            assertEquals(0, tank.amount());
            assertTrue(tank.output.getContainedLumen().isEmpty());
            assertEquals(0, tank.output.drain(star,4000,ILumenHandler.Action.EXECUTE).getAmount());
            assertEquals(n, changed.get());
        }
    }

    @Test void nonIntegralRemainderCannotEatNextBatch() {
        var tank = new ResonanceTank(star,() -> {});
        tank.restore(3901);
        assertFalse(tank.deposit(100));
        assertEquals(3901,tank.amount());
        tank.restore(3900);
        assertTrue(tank.deposit(100));
        assertEquals(4000,tank.amount());
        assertFalse(tank.roomFor(1));
        tank.restore(-1);
        assertEquals(0,tank.amount());
    }
}
