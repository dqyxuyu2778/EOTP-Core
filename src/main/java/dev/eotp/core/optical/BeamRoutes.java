package dev.eotp.core.optical;

import appeng.api.parts.IPartHost;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The native optical tracer calls this on the server thread, never from the render path. */
public final class BeamRoutes {
    private static final RelayCycle<BeamTunnel,BeamProperties> CYCLE = new RelayCycle<>(BeamTunnel::extinguish);
    private BeamRoutes() {}

    public static boolean isRelay(Object source) { return source instanceof RelaySource; }
    public static void arrive(Level level,Vec3i end,BeamProperties ray) {
        if (!(level instanceof ServerLevel) || !Float.isFinite(ray.intensity()) || ray.intensity()<=0) return;
        var pos = end instanceof BlockPos bp ? bp : new BlockPos(end);
        if (!level.hasChunkAt(pos) || !level.getBlockState(pos).hasBlockEntity()
                || !(level.getBlockEntity(pos) instanceof IPartHost host)) return;
        if (host.getPart(ray.direction().getOpposite()) instanceof BeamTunnel input && !input.isOutput()
                && input.getFrequency()!=0) CYCLE.receive(input,ray);
    }
    static void finish(ServerTickEvent.Post event) { CYCLE.finish(BeamTunnel::paired,BeamTunnel::transmit); }
    static void detach(BeamTunnel part) { CYCLE.detach(part); }
    static void stop(ServerStoppedEvent event) { CYCLE.stop(); }
}
