package dev.eotp.core.integration.voidschool;

import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Geometry and balance shared by the projectile and offline regression checks. */
final class NebulaFlareFlight {
    static final float SIZE = .4f;
    static final int MAX_AGE = 50;
    static final double BURST_RADIUS = 1.5625;
    static final double PORT_FORWARD = .87;
    static final int SENSE_RADIUS = 12;
    static final double SPREAD = Math.toRadians(12);
    private static final double TURN = Math.toRadians(37);
    private NebulaFlareFlight() {}

    static int roll(RandomSource rng) { return rng.nextInt(5) == 0 ? 1 : 0; }
    static float speed(int variant) { return variant == 1 ? 1.92f : 1.2f; }
    static float power(float base, int variant) { return variant == 1 ? base * 3 : base; }

    private static Vec3 tangent(Vec3 axis) {
        return axis.cross(Math.abs(axis.y) < .97 ? new Vec3(0,1,0) : new Vec3(1,0,0)).normalize();
    }

    // A circular aperture only for guided shots. Aimed blocks and empty space remain deterministic.
    static Vec3 fan(Vec3 forward, RandomSource random) {
        double angle = Math.sqrt(random.nextDouble()) * SPREAD;
        double phase = random.nextDouble() * Math.PI * 2;
        var side = tangent(forward);
        var up = side.cross(forward);
        return forward.scale(Math.cos(angle))
                .add(side.scale(Math.sin(angle) * Math.cos(phase)))
                .add(up.scale(Math.sin(angle) * Math.sin(phase))).normalize();
    }

    // An initial free step, braking in the tightest part of a hook, then acceleration on exit.
    // Iron's slerp needs a defined turning plane at exactly 180 degrees.
    static Vec3 guide(Vec3 previous, Vec3 aim, int variant) {
        if (aim.lengthSqr() < 1e-10 || previous.lengthSqr() < 1e-10) return previous;
        Vec3 axis = previous.normalize();
        Vec3 desired = aim.normalize();
        double angle = Math.acos(Math.clamp(axis.dot(desired), -1, 1));
        Vec3 heading;
        if (angle < 1e-4) heading = desired;
        else if (angle > Math.PI - 1e-4)
            heading = axis.scale(Math.cos(TURN)).add(tangent(axis).scale(Math.sin(TURN)));
        else heading = Utils.slerp(Math.min(1, TURN / angle), axis, desired);
        if (!Double.isFinite(heading.lengthSqr()) || heading.lengthSqr() < 1e-10) return previous;
        double rate = 1 - .54 * Math.sin(angle);
        return heading.normalize().scale(speed(variant) * rate);
    }

    // SpellPortCasting.caster() puts the feet at portY - .65 and .65 blocks forward of port centre.
    static BlockPos portBehind(Vec3 feet, Vec3 look) {
        return BlockPos.containing(feet.add(0, .65, 0).subtract(look.scale(.65)));
    }

    static Vec3 muzzle(BlockPos port, Vec3 look) {
        return Vec3.atCenterOf(port).add(look.scale(PORT_FORWARD));
    }

    static Vec3 bottom(Vec3 center) { return center.add(0, -SIZE * .5, 0); }
}
