package dev.eotp.core.compat.kubejs;

import dev.eotp.core.compat.aurora.SpecialSource;
import dev.eotp.core.compat.aurora.SpecialSourcePort;
import dev.eotp.core.compat.aurora.SpecialSources;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/**
 * The KubeJS view uses qualified names, never temporary state numbers. Every operation
 * resolves the sided Ars capability afresh; scripts cannot keep a stale controller alive.
 */
public final class SourceBindings {
    public boolean ready() { return SpecialSources.frozen(); }

    public List<String> ids() {
        return SpecialSource.all().stream().map(s -> s.id.toString()).toList();
    }

    public boolean contains(String id) { return type(id) != null; }

    public Map<String, Integer> contents(ServerLevel level, BlockPos pos, @Nullable Direction face) {
        var port = SpecialSourcePort.find(level, pos, face);
        if (port == null) return Map.of();
        var amounts = new LinkedHashMap<String, Integer>();
        port.forEachSpecial((source, amount) -> amounts.merge(source.id.toString(), amount, Math::addExact));
        return Map.copyOf(amounts);
    }

    public int insert(ServerLevel level, BlockPos pos, @Nullable Direction face,
                      String id, long amount, boolean simulate) {
        var kind = type(id);
        if (kind == null || amount <= 0) return 0;
        var port = SpecialSourcePort.find(level, pos, face);
        return port == null ? 0 : port.insertExternal(kind, amount, simulate);
    }

    public int extract(ServerLevel level, BlockPos pos, @Nullable Direction face,
                       String id, long amount, boolean simulate) {
        var kind = type(id);
        if (kind == null || amount <= 0) return 0;
        var port = SpecialSourcePort.find(level, pos, face);
        return port == null ? 0 : port.extract(kind, amount, simulate);
    }

    /** Play an existing transfer after a successful movement. Does not move source. */
    public void showTransfer(ServerLevel level, BlockPos from, BlockPos to, String id) {
        var kind = type(id);
        if (kind != null && level.isLoaded(from) && level.isLoaded(to)) kind.showTransfer(level, from, to);
    }

    private static SpecialSource type(String id) {
        if (id == null || id.isBlank()) return null;
        return SpecialSource.byId(ResourceLocation.tryParse(id.indexOf(':') == -1 ? "eotp_core:" + id : id));
    }
}
