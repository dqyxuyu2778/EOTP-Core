package dev.eotp.core.compat.aurora.jade;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.api.source.ISourceTile;
import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import dev.eotp.core.compat.aurora.SpecialSourcePort;
import dev.eotp.core.compat.aurora.jade.SourceReading.Role;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;

/** Read exactly the block under the crosshair. Only port getters are used. */
final class SourceProbe {
    private static final Direction[] FACES = Direction.values();

    static boolean exposesSource(Object target) {
        return target instanceof ISourceCap || target instanceof ISourceTile
                || target instanceof SpecialSourcePort || target instanceof ISpecialSourceProvider;
    }

    static List<SourceReading> read(Object target, Function<Direction, ISourceCap> port) {
        List<ISourceCap> unique = new ArrayList<>(2);
        List<SourceReading> rows = new ArrayList<>(2);
        add(unique, rows, port, null);
        for (Direction face : FACES) add(unique, rows, port, face);

        // Some older addons implement only the original tile contract.
        if (rows.isEmpty() && target instanceof ISourceCap cap && !known(unique, cap)) collect(cap, rows);
        if (rows.isEmpty() && target instanceof SpecialSourcePort typed && !(target instanceof ISourceCap)) {
            collectSpecial(typed, typed.physicalCapacity(), Role.STORAGE, rows);
        }
        if (rows.isEmpty()) {
            ISourceTile tile = target instanceof ISourceTile t ? t :
                    target instanceof ISpecialSourceProvider p && p.isValid() ? p.getSource() : null;
            if (tile != null) {
                int amount = tile.getSource(), capacity = tile.getMaxSource();
                if (capacity > 0 || amount > 0) rows.add(new SourceReading(null, amount, capacity, Role.STORAGE));
            }
        }
        if (rows.size() == 1) {
            var only = rows.getFirst();
            return List.of(new SourceReading(only.kind(), only.amount(), only.capacity(), Role.STORAGE));
        }
        return rows;
    }

    private static boolean known(List<ISourceCap> all, ISourceCap value) {
        for (var cap : all) if (cap == value || cap.getClass().isRecord() && cap.equals(value)) return true;
        return false;
    }

    private static void add(List<ISourceCap> unique, List<SourceReading> rows,
                            Function<Direction, ISourceCap> port, Direction face) {
        ISourceCap cap = port.apply(face);
        if (cap == null || known(unique, cap)) return;
        int first = rows.size();
        collect(cap, rows);
        if (first == rows.size()) return;
        // Some providers return a new wrapper every lookup. Coalesce identical transient
        // views only. Two stable, independent face tanks with equal contents must survive.
        if (first > 0 && unique.stream().anyMatch(other -> other.getClass() == cap.getClass())
                && rows.subList(0, first).containsAll(rows.subList(first, rows.size()))
                && port.apply(face) != cap) {
            rows.subList(first, rows.size()).clear();
            return;
        }
        unique.add(cap);
    }

    private static void collect(ISourceCap cap, List<SourceReading> rows) {
        var typed = cap instanceof SpecialSourcePort port ? port : null;
        int normal = cap.getSource();
        int capacity = typed != null ? typed.physicalCapacity() : cap.getSourceCapacity();
        Role role = cap.getMaxReceive() > 0 || typed != null && typed.acceptsExternalSpecial()
                ? Role.INPUT : cap.getMaxExtract() > 0 ? Role.OUTPUT : Role.STORAGE;
        int before = rows.size();
        if (typed != null) collectSpecial(typed, capacity, role, rows);
        if (normal > 0 || rows.size() == before && capacity > 0)
            rows.add(new SourceReading(null, normal, capacity, role));
    }

    private static void collectSpecial(SpecialSourcePort port, int capacity, Role role, List<SourceReading> rows) {
        port.forEachSpecial((kind, amount) -> {
            if (kind != null && amount > 0) rows.add(new SourceReading(kind, amount, capacity, role));
        });
    }

    private SourceProbe() {}
}
