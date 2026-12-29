package dev.eotp.core.integration.voidschool;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RecastBindingTest {
    @Test void bothGripsFollowAuthoredBladeExchanges(){
        int[][] keys={{120,2,18},{187,3,19},{209,4,20},{216,5,21},{246,6,22},{260,23,7},
                {270,8,24},{280,9,25},{290,10,26},{304,27,11},{316,12,28},{343,13,29},{368,14,30},{442,15,30}};
        int range=0;
        for(int f=120;f<=529;f++){
            if(range+1<keys.length&&f>=keys[range+1][0])range++;
            for(int h=0;h<2;h++){
                int strike=RuneTwinTimeline.heldStrike(f,h==1);
                boolean logical=RuneTwinTimeline.logicalLeft(strike,h==1);
                assertEquals(keys[range][h+1],RuneTwinTimeline.drawIndex(strike,logical),"frame "+f+", hand "+h);
            }
        }
    }
}
