package dev.eotp.core.optical;

import java.util.*;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamProperties;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamSignal;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamType;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;

/**
 * Optical 0.4.2 carries signals through native glass, splitters, filters, condensers and
 * its own section codec. Modulators only expose 0..200. Lens channels are negative,
 * deterministic and restricted to registered definitions. Never consume user frequencies.
 */
public final class LensBeam {
    private LensBeam() {}
    public static BeamProperties through(BeamProperties input, LensCatalog.Lens lens) {
        var signals = new ArrayList<>(input.signal());
        signals.removeIf(s -> s.freq() == lens.frequency());
        signals.add(new BeamSignal(lens.frequency(),List.of(lens.attribute())));
        int color = lens.color();
        return copy(input,input.direction(),new Vec3i(color >> 16 & 255,color >> 8 & 255,color & 255),List.copyOf(signals));
    }
    public static BeamProperties turn(BeamProperties input, Direction out) {
        return copy(input,out,input.color(),input.signal());
    }
    private static BeamProperties copy(BeamProperties p, Direction dir, Vec3i color, List<BeamSignal> signals) {
        return new BeamProperties(p.intensity(),dir,p.beamType(),p.polarization(),color,signals,p.spin(),
                p.forceVisibility(),p.forcePenetration(),p.isDirty());
    }
    static LensCatalog.Lens decode(BeamSignal s, LensCatalog catalog) {
        if(s.freq() >= 0 || s.message().size() != 1) return null;
        var lens = catalog == null ? LensTypes.byAttribute(s.message().getFirst()) : catalog.forAttribute(s.message().getFirst());
        return lens != null && lens.frequency()==s.freq() ? lens : null;
    }
    public static BeamSignal restored(net.minecraft.nbt.CompoundTag tag, BeamSignal signal, LensCatalog catalog) {
        if (signal == null || signal.freq() >= 0 || !signal.message().isEmpty()) return signal;
        var inner = tag.getCompound("BeamSignal");
        if (inner.getInt("Frequency") != signal.freq()) return signal;
        var messages = inner.getList("Messages", net.minecraft.nbt.Tag.TAG_COMPOUND);
        if (messages.size() != 1) return signal;
        var repaired = new BeamSignal(signal.freq(), List.of(messages.getCompound(0).getString("String")));
        return decode(repaired,catalog) == null ? signal : repaired;
    }
    public static boolean visibleWithAttribute(BeamProperties beam, String attribute) {
        return visibleWithAttribute(beam, attribute, null);
    }
    static boolean visibleWithAttribute(BeamProperties beam, String attribute, LensCatalog catalog) {
        if (beam.beamType() != BeamType.VISIBLE || !Float.isFinite(beam.intensity()) || beam.intensity() <= 0)
            return false;
        for (BeamSignal signal : beam.signal()) {
            var lens = decode(signal, catalog);
            if (lens != null && attribute.equals(lens.attribute())) return true;
        }
        return false;
    }
    public static List<String> attributes(BeamProperties beam) { return attributes(beam,null); }
    static List<String> attributes(BeamProperties beam, LensCatalog catalog) {
        if(beam.signal().isEmpty()) return List.of();
        List<String> out = new ArrayList<>();
        for(BeamSignal s : beam.signal()) {
            var lens = decode(s,catalog);
            if(lens != null && !out.contains(lens.attribute())) out.add(lens.attribute());
        }
        return List.copyOf(out);
    }
}
