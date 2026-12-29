package dev.eotp.core.integration.aoaspells;

/**
 * All numbers are fractions of a single Iron Magic Missile at the same level and power.
 * Geometry, animation LOD and the presence of the ring never affect these budgets.
 */
public final class ScrollRules {
    private ScrollRules() {}
    public static final int BASE_POWER=12, POWER_PER_LEVEL=1;
    public static final float MISSILE_FACTOR=.5f;
    static final int GEAR_REND=9; // Iron Rend X = 50% less armor
    static final int ARC_COUNT=20, SPLINTERS=3;
    static final double ARC_RADIUS=4., ARC_WIDTH=1.25;
    static final int MAX_TARGETS=24;
    static final float SPEED=2.5f, CHILD_SPEED=1.13f;
    static final double SETTLED_SPEED_SQR=.00016;
    static double drag(ScrollStyle s) {
        return s==ScrollStyle.SUN ? .297 : s==ScrollStyle.DESTRUCTION ? .396 : 1.;
    }

    /** Only these non-attack interactions still delegate world changes to the original item. */
    public static boolean interaction(ScrollStyle s) {
        return switch (s) {
            case NATURE, FUNGAL, CORAL, RUNIC -> true;
            default -> false;
        };
    }

    public static int count(ScrollStyle s) {
        return switch (s) {
            case NOXIOUS -> 6;
            case METEOR, FIRESTORM, NIGHTMARE, TANGLE -> 8;
            default -> 1;
        };
    }

    public static float unit(float spellPower) {
        return Float.isFinite(spellPower) ? Math.max(0,spellPower)*MISSILE_FACTOR : 0;
    }
    /** Damage per impact, before situational bonuses and target resistances. */
    public static float fraction(ScrollStyle s) {
        return switch (s) {
            case FIRE -> .90f;
            case FIREFLY -> .80f;
            case AQUATIC, BARON, GHOUL, LUNAR -> 1f;
            case WATER, POWER, UNDERWORLD, ULTIMATUM -> .90f;
            case WIND, POISON, ROSIDIAN, PRIMORDIAL -> .80f;
            case MECHA, WITHER -> .85f;
            case HAUNTERS -> .75f;
            case NOXIOUS -> .23f;
            case CELESTIAL -> 1.48f;
            case METEOR -> .32f;
            case FIRESTORM, NIGHTMARE -> .24f;
            case TANGLE -> .20f;
            case MOONLIGHT -> .85f;
            case STRIKER -> 1.34f;
            case LIGHTNING -> 1.15f;
            case DESTRUCTION -> 1.85f;
            case SUN -> 1.12f;
            case CANDY, JOKER -> .44f;
            case CONCUSSION, ATLANTIC -> .62f;
            case LIGHTSHINE -> .38f;
            case SHYRE -> .67f;
            case SHOW, AMBER, CORAL, REJUVENATION, NATURE, FUNGAL, SURGE, WIZARDS, RUNIC -> 0;
        };
    }
    static float contact(ScrollStyle s,boolean child,boolean wet,boolean airborne,float health,float roll) {
        return switch (s) {
            case FIREFLY -> child ? .24f : fraction(s);
            case GHOUL -> .70f+.60f*Math.clamp(roll,0,1);
            case AQUATIC -> wet ? 1.6f : fraction(s);
            case UNDERWORLD -> airborne ? 1.48f : fraction(s);
            case ULTIMATUM -> health<=.30f ? 1.65f : fraction(s);
            default -> fraction(s);
        };
    }
    // Radiation and pulses are independent of direct impacts. Pulses never invoke contact effects.
    static int life(ScrollStyle s,boolean child,boolean anchored) {
        if(child)return 14;
        if(anchored && s==ScrollStyle.ROSIDIAN)return 180;
        return switch (s) {
            case DESTRUCTION -> 69;
            case SUN -> 260;
            default -> 60;
        };
    }
    static float pulse(ScrollStyle s,int age,boolean anchored) {
        if(age<1 || age>=life(s,false,anchored))return 0;
        return switch (s) {
            case SUN -> age%20==0 ? .10f : 0;
            case HAUNTERS -> age%4==0 ? .21f : 0;
            case ROSIDIAN -> anchored && age%20==0 ? .15f : 0;
            default -> 0;
        };
    }
    static float radius(ScrollStyle s) {
        return switch (s) {
            case HAUNTERS -> 1.45f;
            case SUN -> 3.5f;
            case DESTRUCTION -> 4.0f;
            case CELESTIAL -> 2.85f;
            case METEOR -> 1.85f;
            case FIRESTORM, NIGHTMARE, TANGLE -> 1.58f;
            case MOONLIGHT -> 2.15f;
            case STRIKER -> 1.70f;
            default -> 0;
        };
    }
    static float areaFactor(double distance,double radius) {
        if (!(radius>0) || !Double.isFinite(distance) || distance>radius)return 0;
        return (float)(1-.45*Math.clamp(distance/radius,0,1));
    }
    static boolean inAnnulus(double horizontal, double vertical) {
        return Math.abs(vertical)<=2.65 && Math.abs(horizontal-ARC_RADIUS)<=ARC_WIDTH;
    }
    static int fireTicks(ScrollStyle s,boolean child,boolean pulse) {
        return switch (s) {
            case FIRE -> 80;
            case FIREFLY -> child?20:40;
            case FIRESTORM -> 60;
            case SUN -> pulse?25:80;
            default -> 0;
        };
    }
    static float leech(ScrollStyle s,boolean pulse) {
        if (pulse)return 0;
        return switch (s) {
            case ROSIDIAN -> .25f;
            case LIGHTSHINE -> .30f;
            default -> 0;
        };
    }
    static boolean multi(ScrollStyle s,boolean ring,boolean child,boolean pulse) {
        return ring || child || pulse || count(s)>1 || s.sustained();
    }
}
