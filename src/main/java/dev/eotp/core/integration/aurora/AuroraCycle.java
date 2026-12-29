package dev.eotp.core.integration.aurora;

import static dev.eotp.core.integration.aurora.AuroraMotion.*;

/** Pure schedule. The change of phase is a one-time interlude, never a damaging attack. */
final class AuroraCycle {
    private AuroraCycle(){}
    static boolean crossesHalf(boolean completed,boolean queued,int move,float hp,float maxHp) {
        return !completed && !queued && move!=ASCEND && hp>0 && hp<=.5F*maxHp;
    }
    static int next(int move,boolean awakened) {
        return switch(move) {
            case FANG -> SPIN;
            case SPIN -> RAIN;
            case RAIN -> HORIZON;
            case HORIZON -> awakened ? SKYFALL : FANG;
            case ASCEND -> SKYFALL;
            default -> FANG;
        };
    }
    static int restore(int next,boolean awakened){
        if(next>=RAIN && next<=HORIZON)return next;
        return awakened && next==SKYFALL?SKYFALL:FANG;
    }
}
