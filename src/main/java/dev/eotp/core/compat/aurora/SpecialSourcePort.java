package dev.eotp.core.compat.aurora;

/** Typed view alongside the ordinary Ars capability, in the same physical vessel. */
public interface SpecialSourcePort {
    /** Query the existing Ars sided capability. A null result indicates an untyped or unloaded endpoint. */
    static SpecialSourcePort find(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
                                  net.minecraft.core.Direction face) {
        if (!level.isLoaded(pos)) return null;
        var handler = level.getCapability(com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry.SOURCE_CAPABILITY, pos, face);
        return handler instanceof SpecialSourcePort port ? port : null;
    }
    /** For external producers. Internal generators intentionally reject external insertion. */
    default int insertExternal(SpecialSource type,long amount,boolean simulate) {
        return type != null && amount > 0 && acceptsExternalSpecial() ? receive(type,amount,simulate) : 0;
    }
    SpecialSource kind();
    int specialAmount();
    /** Capacity of the shared reservoir even while normal source insertion is blocked.
     *  Zero means the port only reports an amount (e.g. remote storage). */
    default int physicalCapacity() {
        return this instanceof com.hollingsworth.arsnouveau.api.source.ISourceCap cap ? cap.getSourceCapacity() : 0;
    }
    default void forEachSpecial(java.util.function.ObjIntConsumer<SpecialSource> visitor) {
        SpecialSource type = kind();
        if (type != null) {
            int amount = specialAmount();
            if (amount > 0) visitor.accept(type, amount);
        }
    }
    boolean acceptsExternalSpecial();
    int receive(SpecialSource kind, long amount, boolean simulate);
    int extract(SpecialSource kind, long amount, boolean simulate);
}
