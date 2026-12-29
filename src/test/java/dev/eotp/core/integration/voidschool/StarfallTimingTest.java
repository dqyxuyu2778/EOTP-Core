package dev.eotp.core.integration.voidschool;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class StarfallTimingTest {
    @Test void casterMustFinishTheWholeChannel() {
        assertEquals(412,StarfallTiming.CHANNEL);
        for(boolean cancelled:new boolean[]{false,true})
            for(boolean valid:new boolean[]{false,true})
                for(boolean paid:new boolean[]{false,true})
                    for(int rem=0;rem<=StarfallTiming.CHANNEL;rem++)
                        assertEquals(!cancelled&&valid&&paid&&rem==0,StarfallTiming.released(cancelled,rem,valid,paid));
        assertEquals(120,StarfallTiming.COOLDOWN);
        assertEquals(10,StarfallTiming.MANA);
        assertEquals(10,StarfallTiming.LEVELS);
    }
    @Test void fiveSecondsTenPulses() {
        var pulses=new ArrayList<Integer>();
        for (int i=-2;i<=130;i++) if(StarfallTiming.pulse(i))pulses.add(i);
        assertEquals(List.of(0,10,20,30,40,50,60,70,80,90),pulses);
        assertEquals(100,StarfallTiming.DURATION);
        assertEquals(50,StarfallTiming.DAMAGE_PER_LEVEL);
        assertEquals(5000,StarfallTiming.LEVELS*StarfallTiming.DAMAGE_PER_LEVEL*pulses.size());
    }
    @Test void rotatedFootprintAndExclusions() {
        for(int degrees=-180;degrees<=180;degrees++) {
            double cos=Math.cos(Math.toRadians(degrees)),sin=Math.sin(Math.toRadians(degrees));
            for(double x:new double[]{-16.001,-16,-12,-.03,0,12,16,16.001})
            for(double z:new double[]{-9.001,-9,-5,0,7,9,9.001}) {
                double dx=x*cos-z*sin,dz=x*sin+z*cos;
                boolean inside=StarfallTiming.inside(dx,dz,cos,sin);
                assertEquals(Math.abs(x)<=16 && Math.abs(z)<=9,inside);
                if(inside){
                    assertTrue(Math.abs(dx)<=StarfallTiming.halfX(cos,sin)+1e-6);
                    assertTrue(Math.abs(dz)<=StarfallTiming.halfZ(cos,sin)+1e-6);
                }
            }
        }
    }
    @Test void cameraFitsIndependentOfClientResolution() {
        for(double aspect:new double[]{9./16,1.,4./3,16./10,16./9,21./9,32./9}) {
            double height=StarfallTiming.verticalDistance(40,aspect)*2*Math.tan(Math.toRadians(20));
            assertTrue(height>=18-1e-6 && height*aspect>=32-1e-6);
            assertTrue(Math.abs(height-18)<1e-6 || Math.abs(height*aspect-32)<1e-6);
        }
    }
    @Test void fiveTargetsAndFallback() {
        assertEquals(32,StarfallTiming.RANGE);
        int i=0;
        for(String id:List.of("minecraft:overworld","minecraft:the_nether","twilightforest:twilight_forest",
                "eternal_starlight:starlight","aether:the_aether"))assertEquals(i++,StarfallTiming.destination(id));
        for(String id:List.of("minecraft:the_end","eotp_core:soda_realm","aoa3:abyss","test:unknown"))
            assertEquals(0,StarfallTiming.destination(id));
    }
}