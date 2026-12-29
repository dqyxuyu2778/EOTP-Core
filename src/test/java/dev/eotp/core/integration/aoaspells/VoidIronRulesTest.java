package dev.eotp.core.integration.aoaspells;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static dev.eotp.core.integration.aoaspells.ScrollStyle.*;
import static dev.eotp.core.integration.aoaspells.ScrollRules.*;

/** No client bootstrap. Exercise the rule table used by the actual server combat resolver. */
class VoidIronRulesTest {
    private static final float EPS=.00001f;

    @Test void allRegisteredScrollsHaveAnExplicitRoute(){
        Set<ScrollStyle> delegated=EnumSet.noneOf(ScrollStyle.class);
        Set<ScrollStyle> peaceful=EnumSet.noneOf(ScrollStyle.class);
        Set<ScrollStyle> many=EnumSet.noneOf(ScrollStyle.class);
        for(ScrollStyle s:values()){
            assertNotNull(s.route);
            if(interaction(s))delegated.add(s);
            if(fraction(s)==0)peaceful.add(s);
            if(count(s)>1)many.add(s);
            if(s.shot()||s.ring||s.route==Route.MARK){
                assertFalse(interaction(s));
                assertTrue(fraction(s)>0);
            }
            if(s.ring)assertTrue(s.shot());
            assertTrue(radius(s)>=0 && Float.isFinite(fraction(s)));
        }
        assertEquals(EnumSet.of(RUNIC,NATURE,FUNGAL,CORAL),delegated);
        assertEquals(EnumSet.of(RUNIC,NATURE,FUNGAL,CORAL,AMBER,SHOW,SURGE,WIZARDS,REJUVENATION),peaceful);
        assertEquals(EnumSet.of(NOXIOUS,METEOR,FIRESTORM,NIGHTMARE,TANGLE),many);
        assertEquals(39,values().length-delegated.size());
        assertEquals(34,values().length-peaceful.size());
    }

    @Test void usesIronPowerOnceAndRejectsInvalidSnapshots(){
        assertEquals(6f,unit(BASE_POWER));
        assertEquals(10.5f,unit(BASE_POWER+9*POWER_PER_LEVEL));
        for(int i=1;i<=20;i++){
            float raw=BASE_POWER+(i-1)*POWER_PER_LEVEL;
            assertEquals(unit(raw)*2.3f,unit(raw*2.3f),EPS);
        }
        for(float x:new float[]{Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY,-4f,0})assertEquals(0f,unit(x));
    }

    @Test void sixPelletsShareAPowerBudget(){
        assertEquals(6,count(NOXIOUS));
        assertEquals(1.38f,count(NOXIOUS)*fraction(NOXIOUS),EPS);
        assertEquals(8.28f,count(NOXIOUS)*fraction(NOXIOUS)*unit(BASE_POWER),EPS);
        assertEquals(14.49f,count(NOXIOUS)*fraction(NOXIOUS)*unit(BASE_POWER+9*POWER_PER_LEVEL),EPS);
        for(ScrollStyle s:List.of(METEOR,FIRESTORM,NIGHTMARE,TANGLE)){
            assertEquals(8,count(s));
            assertTrue(count(s)*fraction(s)<=2.56f);
        }
    }

    @Test void fragmentsCannotInheritTheFullHit(){
        assertEquals(3,SPLINTERS);
        float direct=contact(FIREFLY,false,false,false,1,0);
        float shard=contact(FIREFLY,true,false,false,1,0);
        assertEquals(.8f,direct,EPS);
        assertEquals(.24f,shard,EPS);
        assertEquals(1.52f,direct+shard*SPLINTERS,EPS);
        assertEquals(14,life(FIREFLY,true,false));
        assertEquals(20,fireTicks(FIREFLY,true,false));
        assertEquals(40,fireTicks(FIREFLY,false,false));
    }

    @Test void situationalBonusesAreIndependent(){
        for(ScrollStyle s:values()){
            assertEquals(fraction(s),contact(s,false,false,false,1f,.5f),EPS,s.staff);
            if(!EnumSet.of(UNDERWORLD,ULTIMATUM,AQUATIC,GHOUL).contains(s))
                assertEquals(fraction(s),contact(s,false,true,true,.2f,.99f),EPS,s.staff);
        }
        assertEquals(1.6f,contact(AQUATIC,false,true,false,1,0));
        assertEquals(1.48f,contact(UNDERWORLD,false,false,true,1,0));
        assertEquals(1.65f,contact(ULTIMATUM,false,false,false,.30f,0));
        assertEquals(.9f,contact(ULTIMATUM,false,false,false,.301f,0));
        assertEquals(.7f,contact(GHOUL,false,false,false,1,-1),EPS);
        assertEquals(1.3f,contact(GHOUL,false,false,false,1,3),EPS);
    }

    @Test void nativePostHitEffectsApplyToTheCorrectPaths(){
        for(var s:values()){
            assertEquals(0,leech(s,true));
            assertEquals(s==ROSIDIAN?.25f:s==LIGHTSHINE?.30f:0f,leech(s,false));
            if(!EnumSet.of(FIRE,FIRESTORM,FIREFLY,SUN).contains(s))assertEquals(0,fireTicks(s,false,false));
        }
        assertEquals(80,fireTicks(FIRE,false,false));
        assertEquals(25,fireTicks(SUN,false,true));
        assertEquals(80,fireTicks(SUN,false,false));
        assertEquals(50,(GEAR_REND+1)*5);
    }

    @Test void pulsesCannotFireAtBirthOrDoubleChargeTheFinalTick(){
        for(ScrollStyle s:values())for(boolean planted:new boolean[]{false,true}){
            int ttl=life(s,false,planted),hits=0;
            float total=0;
            assertTrue(ttl<=300);
            for(int age=-1;age<ttl+5;age++){
                float p=pulse(s,age,planted);
                if(p>0){
                    assertTrue(age>0&&age<ttl);
                    assertEquals(0,age%(s==HAUNTERS?4:20));
                    hits++;
                    total+=p;
                }
            }
            int n=s==SUN?12:s==HAUNTERS?14:planted&&s==ROSIDIAN?8:0;
            assertEquals(n,hits,s.name());
            assertEquals(n*(s==SUN?.1f:s==HAUNTERS?.21f:.15f),total,EPS);
        }
        assertEquals(69,life(DESTRUCTION,false,true));
        assertEquals(260,life(SUN,false,true));
        assertEquals(180,life(ROSIDIAN,false,true));
        assertEquals(60,life(ROSIDIAN,false,false));
    }

    @Test void ringCadenceDoesNotMultiplyDamageOrUseNormalIFrames(){
        for(ScrollStyle s:values()){
            assertTrue(multi(s,true,false,false));
            assertTrue(multi(s,false,true,false));
            assertTrue(multi(s,false,false,true));
            assertEquals(count(s)>1||s.sustained(),multi(s,false,false,false));
            if(s.ring){
                // A smaller mesh and a shorter trail are visual changes only.
                float h=contact(s,false,false,false,.75f,.5f);
                assertTrue(s.scale(true)<s.scale(false));
                assertEquals(fraction(s),h,EPS);
            }
        }
    }

    @Test void eachBlastHasABoundedFalloff(){
        for(ScrollStyle s:values()){
            double r=radius(s);
            if(r<=0){assertEquals(0f,areaFactor(0,r));continue;}
            assertEquals(1f,areaFactor(0,r));
            assertEquals(.55f,areaFactor(r,r),EPS);
            assertEquals(0f,areaFactor(r+.01,r));
            float last=1;
            for(int i=0;i<=100;i++){
                float now=areaFactor(r*(i/100.),r);
                assertTrue(now<=last && now>=.55f-EPS);
                last=now;
            }
        }
        assertEquals(0f,areaFactor(Double.NaN,3));
        assertEquals(0f,areaFactor(1,Double.NaN));
    }

    @Test void lightningResolvesTheRingAndNotTwentyOverlappingDots(){
        assertEquals(20,ARC_COUNT);
        assertTrue(ARC_COUNT<=MAX_TARGETS);
        assertFalse(inAnnulus(0,0));
        assertFalse(inAnnulus(ARC_RADIUS,2.66));
        assertTrue(inAnnulus(ARC_RADIUS-ARC_WIDTH,0));
        assertTrue(inAnnulus(ARC_RADIUS+ARC_WIDTH,0));
        assertFalse(inAnnulus(ARC_RADIUS-ARC_WIDTH-.001,0));
        assertFalse(inAnnulus(ARC_RADIUS+ARC_WIDTH+.001,0));
        for(int i=0;i<ARC_COUNT*2;i++){
            double a=i*Math.PI/ARC_COUNT;
            assertTrue(inAnnulus(Math.hypot(4*Math.cos(a),4*Math.sin(a)),0));
        }
    }

    @Test void suspendedShotsStopBeforeTimeoutAndFragmentsTravelSlower(){
        assertTrue(CHILD_SPEED<SPEED);
        for(ScrollStyle s:values()){
            if(s!=SUN&&s!=DESTRUCTION){assertEquals(1.,drag(s));continue;}
            int steps=0;double v=SPEED,d=0;
            while(v*v>=SETTLED_SPEED_SQR&&steps<60){d+=v;v*=drag(s);steps++;}
            assertTrue(steps<life(s,false,true) && steps<10);
            assertTrue(s==SUN?d>3.5&&d<3.6:d>4.1&&d<4.2);
        }
    }
}