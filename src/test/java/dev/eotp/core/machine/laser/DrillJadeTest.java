package dev.eotp.core.machine.laser;

import dev.eotp.core.compat.jade.WorkReading;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DrillJadeTest {
    @Test void livingAndContainedUseOneClock() {
        for (int state : new int[]{3,4}) for (int i=0;i<=100;i++) {
            var row=DrillJade.sample(state,i,100,true);
            assertEquals(i,row.percent());
            assertEquals(WorkReading.State.RUNNING,row.state());
            assertEquals(row,WorkReading.read(row.save()));
        }
    }
    @Test void noActiveStatusOnLostPowerOrBackpressure() {
        assertEquals(WorkReading.State.POWER,DrillJade.sample(8,12,100,true).state());
        assertEquals(WorkReading.State.BLOCKED,DrillJade.sample(5,12,100,true).state());
        assertEquals(WorkReading.State.PAUSED,DrillJade.sample(4,12,100,false).state());
        assertEquals(12,DrillJade.sample(8,12,100,true).ticks());
        for (int state : new int[]{0,1,2,6,7}) assertNull(DrillJade.sample(state,0,100,true));
        assertNull(DrillJade.sample(3,0,0,true));
        assertNull(DrillJade.sample(3,101,100,true));
    }
}
