package dev.eotp.core.integration.creeponia.fx;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static dev.eotp.core.integration.creeponia.fx.BlastMesh.*;
import static dev.eotp.core.integration.creeponia.fx.BlastMesh.Kind.*;
class PulseTest {
    @Test void onlyPrimedIdsAndPairedEventUseLens(){
        assertEquals(BLACK_TNT, Kind.find("eotp_core","black_hole_tnt"));
        assertEquals(WHITE_TNT, Kind.find("eotp_core","white_hole_tnt"));
        assertEquals(ANNIHILATION, Kind.find("eotp_core","hole_annihilation"));
        assertFalse(Kind.find("eotp_core","black_hole_creeper").optical());
        assertFalse(Kind.find("eotp_core","white_hole_creeper").optical());
        assertNull(Kind.find("x","black_hole_tnt"));
        assertEquals(42, BLACK_TNT.ticks);assertEquals(36, WHITE_TNT.ticks);
    }
    @Test void noStaleGeometryOrExtraFrames(){
        BlastMesh m=new BlastMesh(new P(2,2,14),new P(0,0,-1));
        for(Kind kind:new Kind[]{BLACK_TNT,WHITE_TNT,ANNIHILATION})for(boolean optical:new boolean[]{false,true}){
            m.add(kind,ZERO,6,101,!optical,optical);
            assertFalse(m.soft.isEmpty());
            m.reset(new P(0,3,7),new P(0,0,-1));
            for(double t:new double[]{-.01,kind.ticks,kind.ticks+.3,Double.NaN})m.add(kind,ZERO,t,4,false,optical);
            assertTrue(m.solids.isEmpty());assertTrue(m.soft.isEmpty());
        }
    }
    @Test void timingAndSeparation(){
        assertTrue(HolePulse.of(BLACK_TNT,12,112).radius()>HolePulse.of(BLACK_TNT,36,112).radius());
        for(int i=0;i<=132;i++){
            double age=i/6.;
            var black=HolePulse.of(BLACK_TNT,age,101);
            var white=HolePulse.of(WHITE_TNT,age,101);
            assertEquals(black.core(),white.core());
            assertEquals(black.radius(),white.radius(),1e-12);
            assertEquals(black.power(),white.power(),1e-12);
            assertEquals(black.spin()-HolePulse.of(BLACK_TNT,0,101).spin(),
                    HolePulse.of(WHITE_TNT,0,101).spin()-white.spin(),1e-12);
        }
        assertTrue(HolePulse.of(WHITE_TNT,16,17).radius()>HolePulse.of(WHITE_TNT,28,17).radius());
        assertEquals(0., HolePulse.waveRadius(HolePulse.DETONATION));
        assertEquals(16., HolePulse.waveRadius(1.37),1e-9);
        assertTrue(HolePulse.waveRadius(.87)>12.);
        assertEquals(1.25*1.169,HolePulse.of(BLACK_TNT,15,17).radius(),1e-9);
        assertEquals(1.25*1.169,HolePulse.of(WHITE_TNT,15,17).radius(),1e-9);
        double last=Double.MAX_VALUE, wave=0;
        for(int frame=0;frame<=ANNIHILATION.ticks*4;frame++) {
            var event=HolePulse.of(ANNIHILATION,frame/4.,68);
            assertEquals(UP.mul(HolePulse.PAIR_HEIGHT),event.core());
            assertTrue(event.radius()<=last);
            last=event.radius();
            double reach=HolePulse.waveRadius(event.time());
            assertTrue(reach>=wave && reach<=16.);
            wave=reach;
        }
        assertEquals(0.,last);
        assertEquals(0.,HolePulse.waveStrength(2.20));
    }
}