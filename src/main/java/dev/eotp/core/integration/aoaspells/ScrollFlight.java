package dev.eotp.core.integration.aoaspells;

/** Implemented only by Core scroll entities. The channel bit belongs to the shot, not the owner's current equipment. */
interface ScrollFlight {
    ScrollStyle design();
    int gate();
    default boolean root(){return false;}
    default boolean fragment(){return false;}
}
