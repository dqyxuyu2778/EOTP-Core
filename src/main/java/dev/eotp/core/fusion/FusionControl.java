package dev.eotp.core.fusion;

import java.util.Objects;
import java.util.function.IntConsumer;

/** Server logic shared by the GUI button and the block's redstone entry point.
 * No tick checks the redstone level, no queued pulse and no second batch on a held line.
 * An unrelated neighbour change while powered may request a new batch, as in DE.
 */
public final class FusionControl {
    public enum Stage { IDLE, START, CHARGING, CRAFTING }
    public interface Inventory {
        void rescan();
        boolean canStart();
        boolean hasOutput();
        boolean lockForBatch();
        boolean stillMatches();
        boolean charged();
        boolean advance();
        void commit();
        void release();
    }
    private final Inventory host;
    private final IntConsumer signalChanged;
    private Stage stage = Stage.IDLE;
    private boolean busy;
    private int last = -1;
    public FusionControl(Inventory host, IntConsumer signalChanged) {
        this.host = Objects.requireNonNull(host);
        this.signalChanged = Objects.requireNonNull(signalChanged);
    }
    public Stage stage() { return stage; }
    void restore(Stage loaded) {
        if (busy) throw new IllegalStateException("Cannot restore a running transaction");
        stage = Objects.requireNonNull(loaded);
        last = -1;
    }
    void abort() {
        if (stage == Stage.IDLE || busy) return;
        busy = true;
        try { finish(); } finally { busy = false; changed(); }
    }
    public int comparator() {
        if (host.hasOutput()) return 15;
        return switch (stage) {
            case IDLE -> host.canStart() ? 1 : 0;
            case START -> 1;
            case CHARGING -> 2;
            case CRAFTING -> 3;
        };
    }
    public void changed() {
        if (busy) return;
        int level = comparator();
        if (last != level) {
            last = level;
            signalChanged.accept(level);
        }
    }
    public boolean neighbor(boolean server, boolean powered) {
        return server && powered && start();
    }
    public boolean start() {
        if (stage != Stage.IDLE || busy) return false;
        busy = true;
        try {
            host.rescan();
            if (!host.canStart() || !host.lockForBatch()) return false;
            stage = Stage.START;
            return true;
        } finally {
            busy = false;
            changed();
        }
    }
    public void tick() {
        if (stage == Stage.IDLE || busy) return;
        busy = true;
        try {
            if (!host.stillMatches()) { finish(); return; }
            switch (stage) {
                case START -> stage = Stage.CHARGING;
                case CHARGING -> { if (host.charged()) stage = Stage.CRAFTING; }
                case CRAFTING -> {
                    if (host.advance()) {
                        // Host is responsible for stack limits and a single atomic commit.
                        host.commit();
                        finish();
                    }
                }
                default -> throw new IllegalStateException();
            }
        } finally {
            busy = false;
            changed();
        }
    }
    private void finish() {
        host.release();
        stage = Stage.IDLE;
    }
}

