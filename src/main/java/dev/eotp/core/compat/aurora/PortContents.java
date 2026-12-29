package dev.eotp.core.compat.aurora;

public interface PortContents extends SpecialSourcePort {
    int physicalCapacity();
    void restoreSpecial(SpecialSource type,int amount);
}
