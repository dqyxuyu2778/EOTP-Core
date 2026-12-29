package dev.eotp.core.integration.revelation;

import dev.eotp.core.client.fx.InkMesh;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OfferingVfxTest {
    private static final int[][] RING={{0,-3},{2,-2},{3,0},{2,2},{0,3},{-2,2},{-3,0},{-2,-2}};
    static final class Capture implements InkMesh {
        int kind, count, bits;
        long path=43, solid=0;
        public void select(int k,int v,double t){
            if(k<0||k>OfferingVfx.JOINT||!Double.isFinite(t))throw new AssertionError("Invalid ink");
            bits|=1<<k; kind=k;
        }
        public void vertex(double x,double y,double z,double u,double v,int c){
            if(!(Double.isFinite(x+y+z+u+v)&&Math.abs(x)<24&&Math.abs(z)<24&&Math.abs(y)<40))
                throw new AssertionError("Out of bounds");
            count++;
            long sample=Double.doubleToLongBits(x*27+y*3+z*.51+v+u)+c+kind;
            path=31*path+sample;
            if(kind==OfferingVfx.SPHERE||kind==OfferingVfx.SILK)solid=31*solid+sample;
        }
    }
    private final OfferingVfx subject=new OfferingVfx();
    private Capture sample(boolean festive,double t,int mask,boolean far,boolean depth){
        var c=new Capture();
        subject.frame(c,festive,t,RING,mask,far,depth,1,0,0,0,.8,-.6);
        assertEquals(0,c.count%4);
        assertTrue(c.count<32768);
        return c;
    }
    @Test void eachAnimationEndsOnTheExistingServerClock() {
        for(boolean holiday : new boolean[]{true,false}){
            double end=RitualLogic.duration("block", holiday?"festive":"stormflash")/20.;
            int mask=holiday?0x89:0x42;
            assertEquals(0,sample(holiday,-.1,mask,false,false).count);
            assertEquals(0,sample(holiday,end,mask,false,false).count);
            assertEquals(0,sample(holiday,end,mask,false,true).count);
            for(int i=0;i<end*60;i++){
                double t=i/60.;
                var c=sample(holiday,t,mask,false,false);
                var d=sample(holiday,t,mask,false,true);
                if(holiday && t<7.19 || !holiday)assertEquals(d.solid,c.solid);
                var far=sample(holiday,t,mask,true,false);
                assertTrue(far.count<=c.count);
            }
        }
        assertEquals(0.,OfferingVfx.resultSize(false,6.23999));
        assertEquals(1.,OfferingVfx.resultSize(false,6.24));
        assertEquals(2.5,OfferingVfx.sphereHeight(6.24),1e-6);
        assertEquals(0.,OfferingVfx.resultSize(true,7.34));
        assertEquals(1.,OfferingVfx.resultSize(true,8.7));
    }
    @Test void replayAndDifferentAltarArrangementsAreIndependent(){
        for(boolean holiday : new boolean[]{true,false}){
            var left=sample(holiday,1.87,0x22,false,false);
            sample(!holiday,4.63,19,false,false);
            var right=sample(holiday,1.87,0x81,false,false);
            var replay=sample(holiday,1.87,0x22,false,false);
            assertNotEquals(left.path,right.path);
            assertEquals(left.path,replay.path);
        }
    }
}

