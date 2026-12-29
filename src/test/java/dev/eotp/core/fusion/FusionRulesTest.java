package dev.eotp.core.fusion;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FusionRulesTest {
    @Test void exactCostSplitIncludesRemainderAndSurvivesReload() {
        for (int n=1; n<=54; n++) for (long cost : new long[]{0,1,3,53,54,55,654321,3_100_000_001L,Long.MAX_VALUE}) {
            var ledger = new FusionLedger(cost,n,new long[0]);
            long sum=0;
            long[] credit=new long[n];
            for(int i=0;i<n;++i) {
                sum=Math.addExact(sum,ledger.target(i));
                assertEquals(ledger.target(i),ledger.target(0)-(i<cost%n || cost%n==0?0:1));
                int amount=(int)Math.min(ledger.target(i),Integer.MAX_VALUE);
                assertEquals(amount,ledger.accept(i,Integer.MAX_VALUE,true));
                assertEquals(0,ledger.stored(i));
                assertEquals(amount,ledger.accept(i,Integer.MAX_VALUE,false));
                credit[i]=ledger.target(i);
            }
            assertEquals(cost,sum);
            assertArrayEquals(ledger.save(),new FusionLedger(cost,n,ledger.save()).save());
            var full = new FusionLedger(cost,n,credit);
            assertTrue(full.charged());
            assertEquals(100,full.percent());
            assertEquals(0,full.accept(n-1,5,false));
        }
    }
    @Test void overlappingTagsAndMaterialsMatchBijectively() {
        assertArrayEquals(new int[]{1,0},FusionMatching.assignment(2,2,(ingredient,port) -> ingredient==0 || port==0));
        assertNull(FusionMatching.assignment(3,3,(ingredient,port)->port<2));
        assertNull(FusionMatching.assignment(2,3,(i,j)->true));
        assertNull(FusionMatching.assignment(1,0,(i,j)->true));
        assertNull(FusionMatching.assignment(55,55,(i,j)->true));
        var ids=FusionMatching.assignment(54,54,(i,j)->j<=53-i);
        for(int i=0;i<54;i++) assertEquals(53-i,ids[i]);
    }
    @Test void allLayoutsKeepMaterialsSeparateFromOneAnotherAndCenter() {
        for(int count=1;count<=54;count++){
            var points=FusionLayout.jei(count);
            assertEquals(count,points.size());
            if(!FusionLayout.scroll(count)) {
                for(var a:points) {
                    assertTrue(a.x()>=0 && a.x()+16<=164 && a.y()>=0 && a.y()+16<=111);
                    assertTrue(a.x()+16<=42 || a.x()>=122);
                    for(var b:points) if(a.index()!=b.index())
                        assertTrue(Math.abs(a.x()-b.x())>=16 || Math.abs(a.y()-b.y())>=16);
                }
            } else {
                long left=points.stream().filter(x->x.side()<0).count();
                assertTrue(Math.abs(count-2*left)<=2);
            }
            int width=FusionLayout.screenWidth(count), center=width/2;
            assertEquals(count<=24 ? 176 : count<=36 ? 218 : count<=48 ? 260 : 302, width);
            assertEquals(center-81,FusionLayout.INVENTORY_X+FusionLayout.margin(count));
            assertEquals(center-40,FusionLayout.CRAFT_X+FusionLayout.margin(count));
            for(int i=0;i<count;i++) {
                var a=FusionLayout.gui(i,count);
                assertTrue(a.x()-1>=7 && a.x()+17<=width-7 && a.y()-1>=22 && a.y()+17<=138);
                // The 2px charge bar must also be outside the central 80px button.
                assertTrue(a.x()+19<=center-40 || a.x()-3>=center+40);
                for(int j=0;j<i;j++) {
                    var b=FusionLayout.gui(j,count);
                    assertTrue(Math.abs(a.x()-b.x())>=20 || Math.abs(a.y()-b.y())>=18);
                }
            }
        }
    }

    @Test void emptyMachineIsCompactAndLimitsAreExplicit() {
        assertEquals(176,FusionLayout.screenWidth(0));
        assertThrows(IllegalArgumentException.class,()->FusionLayout.screenWidth(55));
        assertThrows(IllegalArgumentException.class,()->FusionLayout.gui(1,1));
    }

    private static class Host implements FusionControl.Inventory {
        boolean ready,valid=true,charged,out;
        int commits,ticks,locks,releases;
        public void rescan(){}
        public boolean canStart(){return ready&&!out;}
        public boolean hasOutput(){return out;}
        public boolean lockForBatch(){locks++;return true;}
        public boolean stillMatches(){return valid;}
        public boolean charged(){return charged;}
        public boolean advance(){return ++ticks==97;}
        public void release(){releases++;}
        public void commit(){out=true;commits++;}
    }
    @Test void heldPowerLateEnergyAndInterruptedBeamNeverDuplicateOrConsumeEarly(){
        Host h=new Host();
        List<Integer> signals=new ArrayList<>();
        FusionControl c=new FusionControl(h,signals::add);
        c.changed();
        assertFalse(c.neighbor(true,true));
        h.ready=true;
        c.changed();
        assertFalse(c.neighbor(false,true));
        assertFalse(c.neighbor(true,false));
        assertTrue(c.neighbor(true,true));
        for(int i=0;i<500;i++) {
            assertFalse(c.start());
            c.tick();
        }
        assertEquals(0,h.ticks);
        assertEquals(1,h.locks);
        h.charged=true;
        c.tick();
        for(int i=0;i<96;i++)c.tick();
        assertFalse(h.out);
        c.tick();
        assertTrue(h.out);
        assertEquals(List.of(0,1,2,3,15),signals);
        assertEquals(h.locks,h.releases);
        assertFalse(c.start());
        assertEquals(1,h.commits);
        h.out=false;
        h.ticks=0;
        assertTrue(c.start());
        c.tick();c.tick();c.tick();
        h.valid=false;
        c.tick();
        assertEquals(1,h.commits);
        assertEquals(h.locks,h.releases);
        assertEquals(FusionControl.Stage.IDLE,c.stage());
    }
}
