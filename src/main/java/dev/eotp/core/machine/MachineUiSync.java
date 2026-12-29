package dev.eotp.core.machine;

import com.lowdragmc.lowdraglib2.gui.sync.SyncValue;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Server-owned LDLib2 values. Each widget reacts only to the fields it displays. */
public final class MachineUiSync {
    private MachineUiSync() {}

    public static <T> void bind(UI ui, String key, Class<T> type, T initial, boolean client,
                                Supplier<T> provider, Consumer<T> change) {
        var sync = new SyncValue<>(key, type, initial);
        sync.setToSync(!client);
        sync.setAcceptSync(client);
        if (!client) sync.setValueProvider(provider);
        sync.addListener(change);
        change.accept(client ? initial : provider.get());
        ui.rootElement.addSyncValue(sync);
    }

    public static void workTime(UI ui, boolean client, Supplier<Integer> elapsed, Supplier<Integer> duration,
                                BiConsumer<Integer, Integer> render) {
        // Bind a single snapshot. A recipe switch cannot pair old ticks with a new total.
        bind(ui, "work_time", Long.class, 0L, client,
                () -> (duration.get().longValue() << 32) | Integer.toUnsignedLong(elapsed.get()),
                value -> render.accept(value.intValue(), (int) (value >>> 32)));
    }
}
