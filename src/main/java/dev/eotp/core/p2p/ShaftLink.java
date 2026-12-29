package dev.eotp.core.p2p;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** One directed, non-local Create neighbour. The output joins the input's real KineticNetwork. */
public final class ShaftLink {
    final KineticTunnel input, output;
    private final KineticBlockEntity driver, follower;
    private final float ratio;
    private boolean closed;

    ShaftLink(KineticTunnel input, KineticTunnel output, KineticBlockEntity driver, KineticBlockEntity follower) {
        this.input = input;
        this.output = output;
        this.driver = driver;
        this.follower = follower;
        ratio = ratio(input.getSide(), output.getSide());
    }

    public static int ratio(Direction in, Direction out) {
        // The input points towards its driver and the output towards its load.
        return -in.getAxisDirection().getStep() * out.getAxisDirection().getStep();
    }

    static boolean parallel(Direction port, Direction.Axis axis) { return port.getAxis() == axis; }

    static KineticBlockEntity shaft(BlockEntity tile, Direction side) {
        if (!(tile instanceof KineticBlockEntity shaft) || !(tile instanceof ShaftSocket)
                || tile.isRemoved() || !ShaftBlock.isShaft(tile.getBlockState())) return null;
        return parallel(side, tile.getBlockState().getValue(BlockStateProperties.AXIS)) ? shaft : null;
    }

    private static boolean present(KineticBlockEntity shaft) {
        return shaft.getLevel() instanceof ServerLevel level && !shaft.isRemoved()
                && level.isLoaded(shaft.getBlockPos()) && level.getBlockEntity(shaft.getBlockPos()) == shaft;
    }

    public boolean ownsSource(KineticBlockEntity shaft) {
        return shaft == follower && driver.getBlockPos().equals(shaft.source);
    }

    public float modifier(KineticBlockEntity from, KineticBlockEntity to) {
        if (closed) return 0;
        return (from == driver && to == follower) || (from == follower && to == driver) ? ratio : 0;
    }

    /** Never extend the graph backwards. Keep the existing edge while Create propagates a stop. */
    public BlockPos neighbor(KineticBlockEntity from) {
        if (closed || from != driver || !present(follower)) return null;
        if (ownsSource(follower)) return follower.getBlockPos();
        if (follower.hasSource() || follower.hasNetwork() || follower.getTheoreticalSpeed() != 0
                || driver.getTheoreticalSpeed() == 0 || !driver.hasNetwork()) return null;
        return follower.getBlockPos();
    }

    boolean matches(KineticTunnel out, KineticBlockEntity from, KineticBlockEntity to) {
        return !closed && output == out && driver == from && follower == to
                && ((ShaftSocket)driver).eotp$shaftLink() == this && ((ShaftSocket)follower).eotp$shaftLink() == this;
    }

    boolean connect() {
        if (driver == follower || driver.getLevel() != follower.getLevel()
                || !driver.hasNetwork() || !driver.hasSource() || driver.getTheoreticalSpeed() == 0
                || follower.hasSource() || follower.hasNetwork() || follower.getTheoreticalSpeed() != 0
                || ((ShaftSocket)driver).eotp$shaftLink() != null || ((ShaftSocket)follower).eotp$shaftLink() != null)
            return false;
        ((ShaftSocket)driver).eotp$shaftLink(this);
        ((ShaftSocket)follower).eotp$shaftLink(this);
        input.edge = output.edge = this;
        // Let RotationPropagator set the source, native sequence context and real network membership.
        driver.attachKinetics();
        if (!ownsSource(follower)) {
            close();
            return false;
        }
        return true;
    }

    void close() {
        if (closed) return;
        closed = true;
        if (input.edge == this) input.edge = null;
        if (output.edge == this) output.edge = null;
        if (((ShaftSocket)driver).eotp$shaftLink() == this) ((ShaftSocket)driver).eotp$shaftLink(null);
        if (((ShaftSocket)follower).eotp$shaftLink() == this) ((ShaftSocket)follower).eotp$shaftLink(null);
        if (ownsSource(follower)) release(follower);
    }

    public static void release(KineticBlockEntity follower) {
        if (!present(follower) || !follower.hasSource()) return;
        follower.detachKinetics();
        follower.removeSource();
        follower.sendData();
        follower.attachKinetics();
    }
}
