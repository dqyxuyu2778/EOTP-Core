package dev.eotp.core.optical;

import java.util.ArrayList;
import net.lpcamors.optical.blocks.COBlockEntities;
import net.lpcamors.optical.blocks.COBlocks;
import net.lpcamors.optical.blocks.optical_source.BeamHelper;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamProperties;
import net.lpcamors.optical.blocks.optical_source.GenericOpticalSourceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * A transient ray tracer anchored at the real output part. Never joins the kinetic grid,
 * never replaces the cable bus, never sends an Optical BE packet to the cable position.
 */
final class RelaySource extends GenericOpticalSourceBlockEntity {
    private BeamProperties initial;
    RelaySource(Level level, BlockPos origin) {
        super(COBlockEntities.OPTICAL_SOURCE.get(),origin,COBlocks.OPTICAL_SOURCE.getDefaultState());
        setLevel(level);
    }
    @Override public boolean isActive() { return initial != null; }
    @Override public BeamProperties getInitialBeamProperties() { return initial; }
    void emit(BeamProperties beam) {
        initial = beam;
        oldSections = new ArrayList<>(sections);
        sections.clear();
        propagate(beam,worldPosition,beam.beamType().getRange());
        notifyReceivers();
        for(var segment : sections) {
            if(segment.beamProperties().beamType()!=BeamHelper.BeamType.MICROWAVE) continue;
            var pos = new BlockPos(segment.toPos());
            if(level.hasChunkAt(pos)) segment.beamProperties().incideOnBlock(
                    new BeamHelper.BlockContext(level,level.getBlockState(pos),pos));
        }
    }
    private void notifyReceivers() {
        activators.keySet().removeIf(p -> !level.hasChunkAt(p));
        updateSections();
    }
    void clear() {
        initial = null;
        sections.clear();
        notifyReceivers();
        oldSections.clear();
    }
}
