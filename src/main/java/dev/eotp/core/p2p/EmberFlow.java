package dev.eotp.core.p2p;

import com.rekindled.embers.api.power.IEmberCapability;
import java.util.List;

/** Embers uses native double Ember. Its boolean is execute, the inverse of FE's simulate flag. */
final class EmberFlow {
    private EmberFlow() {}

    static double positive(double value) { return Double.isFinite(value) && value > 0 ? value : 0; }

    static double extract(IEmberCapability tank, double request, boolean execute) {
        if (tank == null || positive(request) == 0) return 0;
        double limit = Math.min(request, positive(tank.removeAmount(request, false)));
        return execute && limit > 0 ? Math.min(limit, positive(tank.removeAmount(limit, true))) : limit;
    }

    static double insert(List<IEmberCapability> tanks, double request, boolean execute) {
        if (positive(request) == 0 || tanks.isEmpty()) return 0;
        // Sort by available room so a nearly full tank gives up the unused portion of its fair share.
        record Target(IEmberCapability tank, double space) {}
        var targets = new java.util.ArrayList<Target>(tanks.size());
        for (var tank : tanks) {
            double space = Math.min(request, positive(tank.addAmount(request, false)));
            if (space > 0) targets.add(new Target(tank, space));
        }
        targets.sort(java.util.Comparator.comparingDouble(Target::space));
        double moved = 0;
        int left = targets.size();
        for (var target : targets) {
            double share = Math.min(target.space(), (request - moved) / left--);
            if (share > 0) moved += execute ? Math.min(share, positive(target.tank().addAmount(share, true))) : share;
        }
        return Math.min(request, moved);
    }
}
