package dev.eotp.core.botanical;

import java.util.Objects;

/** Keeps the startup script name independent of the machine implementation. */
public final class SparkFlow {
    private static volatile Runnable registration;
    private SparkFlow() {}

    public static void bind(Runnable registrar) {
        registration = Objects.requireNonNull(registrar);
    }

    public static void registerType() {
        var registrar = registration;
        if (registrar == null) throw new IllegalStateException("No mechanical plate integration installed");
        registrar.run();
    }
}
