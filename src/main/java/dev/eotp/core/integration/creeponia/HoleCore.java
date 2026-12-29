package dev.eotp.core.integration.creeponia;

import dev.eotp.core.integration.creeponia.fx.BlastMesh.Kind;
import dev.eotp.core.integration.creeponia.fx.HolePulse;
import net.minecraft.world.phys.Vec3;

/** The opaque sphere in the existing effect, excluding the lens, disc and shock wave. */
record HoleCore(Vec3 center, double radius) {
    static HoleCore at(Vec3 anchor, Kind kind, long age) {
        if (age < 0 || age >= kind.ticks) return new HoleCore(anchor, 0);
        var pulse = HolePulse.of(kind, age, 0); // The seed only affects rotation and particles.
        return new HoleCore(anchor.add(0, pulse.core().y(), 0), pulse.radius());
    }

    boolean touches(HoleCore other) {
        double reach = radius + other.radius;
        return radius > 0 && other.radius > 0 && center.distanceToSqr(other.center) <= reach * reach;
    }

    Vec3 contact(HoleCore other) {
        return center.lerp(other.center, radius / (radius + other.radius));
    }
}
