package dev.eotp.core.machine.processing;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WorkCycleTest {
    @Test void ldlibRoundTripAndLegacySave() {
        WorkTestBootstrap.initialize();
        var registries=net.minecraft.core.RegistryAccess.EMPTY;
        var op=new WorkCycle();
        var old=new net.minecraft.nbt.CompoundTag();
        old.putInt("Elapsed",19);
        old.putInt("Duration",20);
        old.putBoolean("Running",true);
        op.load(old,registries);
        assertEquals(19,op.ticks());
        assertTrue(op.tickReserved());
        assertTrue(op.complete());
        op.setRunning(false);
        var fresh=new net.minecraft.nbt.CompoundTag();
        op.save(fresh,registries);
        op.clear();
        op.load(fresh,registries);
        assertTrue(op.complete());
        assertFalse(op.running());
        assertFalse(op.tickReserved());
        assertEquals(20,op.ticks());
        assertEquals(20,op.duration());
        old.remove("Elapsed");
        old.putDouble("Progress",Double.NaN);
        op.load(old,registries);
        assertEquals(0,op.ticks());
        old.putDouble("Progress",12.25);
        op.load(old,registries);
        op.save(fresh,registries);
        var other=new WorkCycle();
        other.load(fresh,registries);
        assertEquals(12.25,other.progress());
    }

    @Test void prepaidBatchStallsWithoutExtraConsumption() {
        var op=new WorkCycle();
        assertFalse(op.tickReserved());
        op.reserve(100);
        assertThrows(IllegalStateException.class,()->op.reserve(49));
        for (int i=0; i<22; i++) assertTrue(op.tickReserved());
        assertTrue(op.setRunning(false));
        assertFalse(op.setRunning(false));
        for (int i=0; i<400; i++) assertFalse(op.tickReserved());
        assertEquals(.22,op.projected(42,.5f),1e-6);
        assertTrue(op.setRunning(true));
        assertEquals(.255,op.projected(3,.5f),1e-6);
        for(int i=0; i<78; i++) assertTrue(op.tickReserved());
        assertTrue(op.complete());
        for(int i=0; i<50; i++) assertFalse(op.tickReserved());
        assertEquals(100,op.ticks());
        assertEquals(1000,op.permille(100));
        op.clear();
        assertFalse(op.complete());
        assertFalse(op.running());
        assertEquals(0,op.ticks());
    }
    @Test void fractionalProgressAndNativeStepsDoNotOverspend() {
        var op=new WorkCycle();
        assertFalse(op.advance(5,1.25));
        assertEquals(250,op.permille(5));
        assertTrue(op.advance(5,100));
        assertEquals(5,op.ticks());
        op.restore(95);
        assertEquals(2,op.quote(97,6));
        assertTrue(op.advance(97,2));
        assertEquals(0,op.quote(97,6));
        for(double d:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY}) {
            op.restore(d);
            assertEquals(0,op.ticks());
            assertThrows(IllegalArgumentException.class,()->op.advance(5,d));
        }
    }
    @Test void completionUsesTheOriginalServerDeadline() {
        assertFalse(WorkCycle.due(15,16,0));
        assertFalse(WorkCycle.due(100,16,85));
        assertTrue(WorkCycle.due(101,16,85));
        assertTrue(WorkCycle.due(500,16,85));
    }
}
