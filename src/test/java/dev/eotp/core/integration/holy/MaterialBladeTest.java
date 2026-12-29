package dev.eotp.core.integration.holy;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MaterialBladeTest {
    // Target boxes from the approved three-hit Blockbench preview.
    private static final Vec3[] TARGETS = {
        new Vec3(-.40669666,-.70441928,3.88935199), new Vec3(-.00611308,-.01058816,5.86392373),
        new Vec3(.34811558,.60295387,6.78499689), new Vec3(.64388692,-.39058816,5.86392373)
    };
    private static final double[] TIMES = {25.502318,37.331671,47.842949};
    private static final Vec3[] POINTS = {
        new Vec3(-.38071590,-.65941928,3.84435199), new Vec3(.01986768,.03441184,5.81892373),
        new Vec3(.37409634,.64795387,6.73999689)
    };
    @Test void matchesAllThreeImpactsAndMissAtWorldCoordinates() {
        org.junit.jupiter.api.Assumptions.assumeTrue(
                MaterialBlade.class.getResource("/data/eotp_core/trinity_material/path.bin") != null,
                "The optional three-hit trajectory data is not part of the public source tree.");
        var blade=MaterialBlade.load();
        var origin=new Vec3(38000,72,-29000);
        for (int quarter=0;quarter<4;quarter++) {
            float yaw=(float)(quarter*Math.PI*.5);
            boolean[] found=new boolean[TARGETS.length];
            for(int f=0;f<blade.frames;f++) {
                var sweep=blade.sweep(f,origin,0,yaw);
                for(int i=0;i<TARGETS.length;i++) {
                    if(found[i]) continue;
                    Vec3 p=TARGETS[i].yRot(yaw).add(origin);
                    var hit=sweep.firstContact(new AABB(p,p).inflate(.045));
                    if(hit==null) continue;
                    assertTrue(i<TIMES.length,"off-blade target was struck");
                    assertEquals(TIMES[i],f-1+hit.time(),.001);
                    assertTrue(hit.point().distanceTo(POINTS[i].yRot(yaw).add(origin))<.001);
                    found[i]=true;
                }
            }
            assertArrayEquals(new boolean[]{true,true,true,false},found);
        }
    }
}
