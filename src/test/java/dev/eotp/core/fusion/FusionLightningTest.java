package dev.eotp.core.fusion;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FusionLightningTest {
    private static final class Mesh implements FusionLightning.Vertex {
        int count;
        long hash;
        boolean bright;
        @Override public void vertex(Vec3 p, int rgb, double alpha) {
            assertTrue(p.lengthSqr() <= 1.5 * 1.5);
            assertTrue(alpha >= 0 && alpha <= 1);
            hash = 31 * hash + p.hashCode();
            bright |= rgb == 0xfaffff && alpha > .05;
            count++;
        }
    }
    private static Mesh draw(FusionControl.Stage stage, double age, long pos) {
        Mesh result = new Mesh();
        FusionLightning.draw(result, stage, age, pos, 0x9393fc, 0xf792c1);
        return result;
    }
    @Test void onlyDuringTheCraftWindow() {
        for (var s : FusionControl.Stage.values()) {
            if (s != FusionControl.Stage.CRAFTING) assertEquals(0, draw(s, 12, 3).count);
        }
        var active = FusionControl.Stage.CRAFTING;
        assertEquals(0, draw(active, -.01, 0).count);
        assertEquals(0, draw(active, FusionCore.WORK_TICKS, 0).count);
        for (int t = 0; t < FusionCore.WORK_TICKS * 2; t++) {
            var mesh = draw(active, t * .5, t * 472385L);
            assertTrue(mesh.bright);
            assertEquals(0, mesh.count % 4);
            assertTrue(mesh.count <= 1920);
        }
    }
    @Test void pausedFramesReproduceAndDifferentCoresDoNotSync() {
        var active = FusionControl.Stage.CRAFTING;
        var frame = draw(active, 4.3, 321);
        assertEquals(frame.hash, draw(active, 4.3, 321).hash);
        assertNotEquals(frame.hash, draw(active, 4.3, 8).hash);
        assertNotEquals(frame.hash, draw(active, 10, 321).hash);
    }
    @Test void lastFeUnlocksCraftingBeforeAnyWorkOrConsumption() {
        class Batch implements FusionControl.Inventory {
            final FusionLedger ledger = new FusionLedger(1001, 2, new long[0]);
            int work, commits, releases;
            public void rescan() {}
            public boolean canStart() { return !hasOutput(); }
            public boolean hasOutput() { return commits != 0; }
            public boolean lockForBatch() { return true; }
            public boolean stillMatches() { return true; }
            public boolean charged() { return ledger.charged(); }
            public boolean advance() { return ++work >= FusionCore.WORK_TICKS; }
            public void commit() { commits++; }
            public void release() { releases++; }
        }
        var host = new Batch();
        var control = new FusionControl(host, level -> {});
        assertTrue(control.start());
        control.tick();
        assertEquals(501, host.ledger.accept(0, 1001, false));
        assertEquals(499, host.ledger.accept(1, 499, false));
        assertEquals(0, host.ledger.accept(0, 1, false));
        assertEquals(1, host.ledger.accept(1, 1, true));
        for (int i = 0; i < 500; i++) control.tick();
        assertEquals(FusionControl.Stage.CHARGING, control.stage());
        assertEquals(0, host.work);
        assertEquals(0, host.commits);
        assertEquals(0, draw(control.stage(), host.work, 0).count);
        assertEquals(1, host.ledger.accept(1, 1, false));
        control.tick();
        assertEquals(FusionControl.Stage.CRAFTING, control.stage());
        assertEquals(0, host.work);
        assertTrue(draw(control.stage(), host.work, 0).bright);
        assertEquals(0, host.ledger.accept(1, 5, false));
        for (int i = 1; i < FusionCore.WORK_TICKS; i++) control.tick();
        assertEquals(0, host.commits);
        assertEquals(96, host.work);
        control.tick();
        assertEquals(1, host.commits);
        assertEquals(1, host.releases);
        assertEquals(FusionControl.Stage.IDLE, control.stage());
        assertEquals(0, draw(control.stage(), 0, 0).count);
    }
}
