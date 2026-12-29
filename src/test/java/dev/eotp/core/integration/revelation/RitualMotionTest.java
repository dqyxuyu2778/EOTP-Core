package dev.eotp.core.integration.revelation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class RitualMotionTest {
    @Test void theVolumeFormsAtPlacementAndExpiresAtItsApprovedTime() {
        var wave=new StormflashWave();
        class Summary implements StormflashWave.Sink {
            int count;
            double radius;
            public void vertex(float x,float y,float z,int ink) {
                if(!Float.isFinite(x+y+z) || (ink>>>24)<8)throw new AssertionError("bad discharge");
                count++;
                radius=Math.max(radius,Math.hypot(x,z));
            }
        }
        var none=new Summary();
        for(double t:new double[]{0,6.22,6.24,7.44,8.4})wave.draw(t,none);
        assertEquals(0,none.count);
        var approved=new Summary();
        for(int i=0;i<36;i++)wave.draw((188+i)/30.,approved);
        assertEquals(210052,approved.count);
        assertTrue(approved.radius>10 && approved.radius<12);
        var two=new Summary();
        wave.draw(6.61,two);
        var three=new Summary();
        wave.draw(6.616,three);
        assertTrue(two.radius>0 && three.radius>two.radius);
    }
    @Test void theSnowCanBeReconstructedInArbitraryOrder() {
        var pose=new float[9];var other=new float[9];
        for(int i=0;i<85;i++){
            assertEquals(i,FestiveAltarEffect.emitter("snow_"+i));
            for(int j=0;j<306;j++){
                double t=j/30.;
                FestiveAltarEffect.sample(i,t,pose);
                FestiveAltarEffect.sample(i,9.5,other);
                assertTrue(other[8]<.0002);
                FestiveAltarEffect.sample(i,t,other);
                assertArrayEquals(pose,other);
                assertEquals(pose[6],pose[8]);
                assertTrue(pose[6]>0 && pose[6]<=1);
            }
        }
        int white=FestiveAltarEffect.emitter("white_descent");
        FestiveAltarEffect.sample(white,5.63,pose);
        assertEquals(5.55,pose[1],.0001);
        FestiveAltarEffect.sample(white,7.04,pose);
        assertEquals(0,pose[1],.0001);
        assertEquals(1,pose[6],.0001);
    }
}
