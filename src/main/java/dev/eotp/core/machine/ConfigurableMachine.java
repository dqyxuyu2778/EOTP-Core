package dev.eotp.core.machine;
import appeng.api.stacks.AEKey;
public interface ConfigurableMachine {
    default boolean supportsMark(){return true;}
    default String details(){return "";}
    AEKey markedKey();
    boolean acceptsKey(AEKey key);
    void mark(AEKey key);
    default int radius(){return 0;}
    default void radius(int value){}
    long storedAmount();
    String status();
}
