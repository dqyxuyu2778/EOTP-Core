package dev.eotp.core.integration.aoaspells;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static dev.eotp.core.integration.aoaspells.ScrollArt.*;
import static dev.eotp.core.integration.aoaspells.ScrollStyle.*;
import static java.lang.Math.*;

class VoidScrollTest {
    private static final Set<ScrollStyle> APPROVED=EnumSet.of(FIRE,FIREFLY,AQUATIC,WATER,WIND,BARON,POWER,MECHA,
            HAUNTERS,POISON,NOXIOUS,WITHER,PRIMORDIAL,UNDERWORLD,DESTRUCTION,SUN,ROSIDIAN,SHYRE,ULTIMATUM);
    private static final ScrollArt.Sink CHECK=(a,b,c,d,rgb,alpha,k,x,y,z)->{
        assertTrue(Double.isFinite(a.sq()+b.sq()+c.sq()+d.sq()));
        assertTrue(alpha>0&&alpha<=255);
        assertTrue((k&63)<=31);
        assertTrue(Float.isFinite(Float.float16ToFloat((short)x)+Float.float16ToFloat((short)y)+Float.float16ToFloat((short)z)));
    };
    private static ScrollArt canvas(){return new ScrollArt(CHECK,new V(0,2,7),X,Y);}
    @Test void idsPreserveTheOriginalWhitelist(){
        assertEquals(43,values().length);
        assertEquals(19,RING.size());
        assertEquals(27,Arrays.stream(values()).filter(ScrollStyle::shot).count());
        assertNull(get("eotp_core:aoa_hive_staff"));
        assertNull(fromWire(-1));assertNull(fromWire(255));
        for(ScrollStyle s:values()){
            assertSame(s,get(s.spell));assertSame(s,get(s.staff));assertSame(s,fromWire(s.ordinal()));
            assertEquals(APPROVED.contains(s),RING.contains(s.staff));
            assertEquals(s.ring,RING.contains(s.staff));
            assertEquals(.65,s.scale(true));assertEquals(.60,s.trail(true));
            if(s.shot())assertEquals(.60,ScrollBolts.trailTicks(s,true,false)/ScrollBolts.trailTicks(s,false,false),1.e-8);
        }
        assertNotEquals(FIRE.color,BARON.color);assertNotEquals(UNDERWORLD.accent,WITHER.accent);
    }
    @Test void ringSweepsEachGateExactlyOnceAndLoops(){
        var visited=new HashSet<Integer>();
        for(int i=0;i<23;i++){
            int gate=ScrollOrbit.node(i);
            assertTrue(gate>=0&&gate<23);assertTrue(visited.add(gate));
            assertEquals(gate,ScrollOrbit.node(i+23));
            for(int j=0;j<=1800;j+=3) {
                double t=ScrollOrbit.seconds(j,.5F);
                double x=ScrollOrbit.right(gate,t),y=ScrollOrbit.up(gate,t);
                assertEquals(ScrollOrbit.radius(gate),hypot(x,y),1e-8);
                assertEquals(x,ScrollOrbit.right(gate,t+90),1e-8);
                assertEquals(y,ScrollOrbit.up(gate,t+90),1e-8);
            }
        }
        assertEquals(23,visited.size());
        assertEquals(23,new HashSet<>(visited).size());
        assertEquals(8,visited.stream().filter(i->i>=15).count());
        assertEquals(.0,ScrollOrbit.seconds(1800,0));
        assertEquals(12.,toDegrees(atan(ScrollOrbit.spread(5))),1.e-5);
        for(int j=0;j<3;j++){
            assertEquals(-ScrollOrbit.spread(j),ScrollOrbit.spread(5-j),1e-8);
            assertEquals(-ScrollOrbit.rise(j),ScrollOrbit.rise(5-j),1e-8);
        }
    }
    @Test void allEffectsGenerateFiniteGeometryIncludingVerticalAndStationary(){
        for(ScrollStyle s:values())for(boolean ring:new boolean[]{false,true}){
            if(ring&&!s.ring)continue;
            var g=canvas();
            if(ring)g.gate(s,Z,X,Y,1.3);
            else ScrollFields.cast(g,s,Z,Z,X,new V[]{X.up(.1),Z.plus(X)},s.shot()?1.9:5,3977,1);
            assertTrue(g.count>0,s.staff);
            if(!s.shot())continue;
            for(V dir:new V[]{X,Y,Y.mul(-1),Z,ZERO})for(double t:new double[]{.3,1.05,2.8,6.,54.,69.,251.}){
                g=canvas();
                ScrollBolts.flight(g,s,age->dir.mul(-age),dir,t,ring,false,1229,1);
                assertTrue(g.count>0&&g.count<225,s.staff+" quads="+g.count);
            }
            g=canvas();
            ScrollImpacts.hit(g,s,ENTITY,X,Y,Z,1.23,ring,727,1.);
            assertTrue(g.count>0,s.staff);
            if(s==ROSIDIAN)ScrollImpacts.briar(g,X,6.,112,ring,1.);
        }
    }
    @Test void onlyAdjacentChannelEventsAreCollapsedAndVisualsExpire(){
        var s=new ScrollScene();
        for(int i=0;i<6;i++)s.add(NOXIOUS,ENTITY,1,4,2,Z.up(i*.033),ScrollScene.NONE,0);
        assertEquals(1,s.size());
        s.add(NOXIOUS,ENTITY,1,6,2,Z,ScrollScene.NONE,0);
        s.add(NOXIOUS,ENTITY,2,4,2,Z,ScrollScene.NONE,0);
        s.add(NOXIOUS,ENTITY,1,4,2,Z.up(2),ScrollScene.NONE,0);
        s.add(POISON,ENTITY,1,4,2,Z,ScrollScene.NONE,0);
        s.add(NOXIOUS,ENTITY,1,4,-1,Z,ScrollScene.NONE,0);
        assertEquals(6,s.size());
        var group=new ScrollScene.Groups();
        assertTrue(group.accept(SUN,1,X,true,true));
        assertFalse(group.accept(SUN,1,X.up(.2),true,true));
        assertTrue(group.accept(SUN,2,X,true,true));
        assertTrue(group.accept(SUN,1,X,false,true));
        assertTrue(group.accept(SUN,1,X,true,false));
        assertTrue(group.accept(DESTRUCTION,1,X,true,true));
        group.begin();assertTrue(group.accept(SUN,1,X,true,true));
        for(int j=0;j<1000;j++)s.add(FIRE,CAST,1,4,j%23,X,ScrollScene.NONE,0);
        assertEquals(ScrollScene.MAX_EVENTS,s.size());
        s.expire(50);assertEquals(0,s.size());
    }
    @Test void nineSlotsUnderSustainedLoadLeaveNoOrphans(){
        var s=new ScrollScene();
        var owner=new ScrollScene.Actor(ZERO,X,-PI*.5,false,false);
        int high=0;
        for(int i=0;i<600;i++){
            if(i%2==0){
                int node=ScrollOrbit.node(i/2);
                s.add(NOXIOUS,CAST,1,0,node,owner.portal(node,i/20.),ScrollScene.NONE,i);
                for(int k=0;k<6;k++)s.add(NOXIOUS,ENTITY,1,4,node,X.mul(7).up(.01*k),ScrollScene.NONE,i);
            }
            s.expire(i);high=max(high,s.size());
            ScrollArt g=canvas();
            s.draw(g,i,.33f,id->id==1?owner:null);
            assertTrue(g.count<1100);
        }
        assertTrue(high<=9);
        s.expire(671);assertEquals(0,s.size());
    }
}
