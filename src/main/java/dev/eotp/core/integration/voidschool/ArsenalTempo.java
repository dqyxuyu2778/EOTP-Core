package dev.eotp.core.integration.voidschool;

/** Shared server-safe schedule, with no renderer dependencies. */
public final class ArsenalTempo {
    private ArsenalTempo(){}
    /** The approved HoV reference is sampled at 100 ms. Six hit intervals span 17 frames. */
    public static int volleyTick(int wave){return 44+(17*wave+1)/3;}
    public static int preFire(int i){return 6+i%4;}
    public static final double FLIGHT=1.8;
}
