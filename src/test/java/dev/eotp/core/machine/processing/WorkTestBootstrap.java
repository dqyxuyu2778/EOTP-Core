package dev.eotp.core.machine.processing;

import com.lowdragmc.lowdraglib2.syncdata.AccessorRegistries;
import com.lowdragmc.lowdraglib2.syncdata.accessor.direct.PrimitiveAccessor;
import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;

/** JUnit has no FML common setup. Use LDLib2's own primitives, without its unrelated client registrations. */
public final class WorkTestBootstrap {
    private WorkTestBootstrap() {}

    public static synchronized void initialize() {
        if (AccessorRegistries.findByClassOrNull(int.class) == null)
            AccessorRegistries.registerAccessor(PrimitiveAccessor.of(Codec.INT, ByteBufCodecs.VAR_INT, int.class, Integer.class));
        if (AccessorRegistries.findByClassOrNull(double.class) == null)
            AccessorRegistries.registerAccessor(PrimitiveAccessor.of(Codec.DOUBLE, ByteBufCodecs.DOUBLE, double.class, Double.class));
        if (AccessorRegistries.findByClassOrNull(boolean.class) == null)
            AccessorRegistries.registerAccessor(PrimitiveAccessor.of(Codec.BOOL, ByteBufCodecs.BOOL, boolean.class, Boolean.class));
    }
}
