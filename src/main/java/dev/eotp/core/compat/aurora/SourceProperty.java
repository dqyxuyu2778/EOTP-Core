package dev.eotp.core.compat.aurora;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.IntStream;
import net.minecraft.world.level.block.state.properties.Property;

/** Existing state names stay numeric. Save custom creative jars by ID even if the sorted index changes. */
public final class SourceProperty extends Property<Integer> {
    private final int offset;
    private volatile List<Integer> values;
    public SourceProperty(String name, boolean hasOrdinaryMark) {
        super(name,Integer.class);
        offset = hasOrdinaryMark ? 1 : 0;
    }
    @Override public Collection<Integer> getPossibleValues() {
        var result = values;
        if (result == null) {
            result = IntStream.rangeClosed(0, SpecialSource.maxJarState()+offset).boxed().toList();
            if (SpecialSources.frozen()) values = result;
        }
        return result;
    }
    @Override public String getName(Integer index) {
        var type = SpecialSource.byState(index - offset);
        return type == null || !type.custom() ? index.toString() : nameOf(type);
    }
    static String nameOf(SpecialSource type) {
        return "s_" + HexFormat.of().formatHex(type.id.toString().getBytes(StandardCharsets.UTF_8));
    }
    @Override public Optional<Integer> getValue(String name) {
        for (int value : getPossibleValues()) if (getName(value).equals(name)) return Optional.of(value);
        return Optional.empty();
    }
}
