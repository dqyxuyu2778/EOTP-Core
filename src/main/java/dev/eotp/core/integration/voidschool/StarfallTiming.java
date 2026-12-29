package dev.eotp.core.integration.voidschool;

/** The ground footprint uses the same basis as the caster's top-down camera. */
public final class StarfallTiming {
    public static final int CHANNEL=412, PULSE=10, DURATION=100;
    public static final int DAMAGE_PER_LEVEL=50, MANA=10, LEVELS=10, COOLDOWN=120, RANGE=32;
    public static final double SIDE=16, FORWARD=9;
    private StarfallTiming() {}
    public static boolean released(boolean cancelled,int remaining,boolean valid,boolean paid) {
        return !cancelled && remaining==0 && valid && paid;
    }
    public static boolean pulse(int age) {
        return age>=0 && age<DURATION && age%PULSE==0;
    }
    /** Test the target centre on the rotated ground plane. Do not hit the corners of the broad-phase AABB. */
    public static boolean inside(double x,double z,double cos,double sin) {
        return Math.abs(cos*x+sin*z)<=SIDE+1e-7 && Math.abs(-sin*x+cos*z)<=FORWARD+1e-7;
    }
    public static double halfX(double cos,double sin) {return Math.abs(cos)*SIDE+Math.abs(sin)*FORWARD;}
    public static double halfZ(double cos,double sin) {return Math.abs(sin)*SIDE+Math.abs(cos)*FORWARD;}
    public static double verticalDistance(double fov,double aspect) {
        return Math.max(FORWARD,SIDE/aspect)/Math.tan(Math.toRadians(fov)*.5);
    }
    public static int destination(String dimension) {
        return switch(dimension) {
            case "minecraft:the_nether" -> 1;
            case "twilightforest:twilight_forest" -> 2;
            case "eternal_starlight:starlight" -> 3;
            case "aether:the_aether" -> 4;
            default -> 0;
        };
    }
}
