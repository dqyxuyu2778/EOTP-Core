package dev.eotp.core.integration.revelation;

import dev.eotp.core.compat.jade.WorkReading;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AltarJadeTest {
    @Test void everyRitualIncludesTheSameWindupAsItsPanel() {
        for (String action : new String[]{"item","block","reveal","summon"}) {
            for (String sigil : (action.equals("reveal") ? new String[]{"neptune","valkyrie","phoenix"}
                    : new String[]{"crafting","stormflash","festive","eots"})) {
                int duration = RitualLogic.duration(action,sigil);
                var root = new CompoundTag();
                var job = new CompoundTag();
                job.putLong("start",1040);
                job.putInt("duration",duration);
                job.putString("action",action);
                root.put(action.equals("reveal") ? "altar_revelation" : "altar_ritual",job);
                var before = root.copy();
                for (int elapsed = 0; elapsed <= duration+42; elapsed++) {
                    var sample = AltarJade.sample(root,1000L+elapsed);
                    var row = WorkReading.read(sample);
                    assertNotNull(row);
                    assertEquals(Math.min(elapsed,duration+40),row.ticks());
                    assertEquals(duration+40,row.total());
                    assertEquals(elapsed>=duration+40 ? WorkReading.State.FINISHING : WorkReading.State.RUNNING, row.state());
                    assertEquals(elapsed>=duration+40, row.percent()==100);
                    assertTrue(sample.getInt("rgb")>0);
                    assertFalse(sample.contains("owner"));
                }
                assertEquals(before,root);
            }
        }
    }
    @Test void noGhostJobAfterFinishingOrOnInvalidNbt() {
        var data = new CompoundTag();
        assertNull(AltarJade.sample(data,100));
        data.put("altar_finished",new CompoundTag());
        assertNull(AltarJade.sample(data,100));
        var job=new CompoundTag();
        data.put("altar_ritual",job);
        job.putInt("duration",200);job.putString("action","item");
        assertNull(AltarJade.sample(data,100));
        job.putLong("start",120);job.putInt("duration",Integer.MAX_VALUE);
        assertNull(AltarJade.sample(data,100));
        job.putInt("duration",200);job.putString("action","no_such_ritual");
        assertNull(AltarJade.sample(data,100));
    }
}
