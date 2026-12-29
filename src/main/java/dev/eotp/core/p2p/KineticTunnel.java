package dev.eotp.core.p2p;

import appeng.api.networking.*;
import appeng.api.networking.ticking.*;
import appeng.api.parts.*;
import appeng.items.parts.PartModels;
import appeng.parts.p2p.*;
import dev.eotp.core.EOTPCore;
import java.util.List;

public final class KineticTunnel extends DirectTunnel<KineticTunnel> {
    public static final String ID = "kinetic_p2p_tunnel";
    private static final P2PModels MODELS = new P2PModels(EOTPCore.id("part/p2p/" + ID));
    private static final TickingRequest UPDATE = new TickingRequest(1, 5, false, 1);
    ShaftLink edge;

    static void register() { TunnelParts.add(ID, KineticTunnel.class, KineticTunnel::new); }
    public KineticTunnel(IPartItem<?> item) { super(item); }

    @PartModels public static List<IPartModel> getModels() { return MODELS.getModels(); }
    @Override public IPartModel getStaticModels() { return MODELS.getModel(isPowered(), isActive()); }
    @Override protected boolean compatibleLevel(P2PTunnelPart<?> other) { return getLevel() == other.getLevel(); }
    @Override public TickingRequest getTickingRequest(IGridNode node) { return UPDATE; }

    @Override public TickRateModulation tickingRequest(IGridNode node, int elapsed) {
        if (isOutput()) return TickRateModulation.SLOWER;
        var out = paired();
        var from = out == null ? null : ShaftLink.shaft(adjacent(), getSide());
        var to = from == null ? null : ShaftLink.shaft(out.adjacent(), out.getSide());
        if (edge != null) {
            if (!edge.matches(out, from, to) || !edge.ownsSource(to) || !from.hasNetwork()
                    || !from.network.equals(to.network) || from.getTheoreticalSpeed() == 0) {
                disconnect();
            } else return TickRateModulation.URGENT;
        }
        if (to != null && new ShaftLink(this, out, from, to).connect()) return TickRateModulation.URGENT;
        return TickRateModulation.SLOWER;
    }

    private void disconnect() { if (edge != null) edge.close(); }

    @Override public void onTunnelNetworkChange() {
        super.onTunnelNetworkChange();
        if (edge != null && edge.input.paired() != edge.output) disconnect();
    }
    @Override protected void onMainNodeStateChanged(IGridNodeListener.State reason) {
        super.onMainNodeStateChanged(reason);
        if (edge != null && (!getMainNode().isOnline() || !getMainNode().isActive())) disconnect();
    }
    @Override public void removeFromWorld() {
        disconnect();
        super.removeFromWorld();
    }
}
