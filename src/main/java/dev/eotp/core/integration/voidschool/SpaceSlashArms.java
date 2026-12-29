package dev.eotp.core.integration.voidschool;

import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Supplier;

/** Only the two rigid arm bones need sub-tick correction; Iron's still owns the cast and its pose. */
final class SpaceSlashArms implements IAnimation {
    private final DoubleUnaryOperator clock;
    private final Supplier<SpaceSlashPlayback> clip;
    private SpaceSlashPlayback sampled;
    private float frame = -1;
    private SpaceSlashRig.Arm right, left;

    SpaceSlashArms(DoubleUnaryOperator clock, Supplier<SpaceSlashPlayback> clip) {
        this.clock = clock;
        this.clip = clip;
    }

    @Override public boolean isActive() {
        double time = clock.applyAsDouble(0);
        return time >= 0 && time < SpaceSlashRig.FRAMES && clip.get() != null;
    }

    @Override public void setupAnim(float partial) {
        float t = (float)clock.applyAsDouble(partial);
        var current = clip.get();
        if (t == frame && current == sampled) return;
        frame = t;
        sampled = current;
        if (current == null || !(t >= 0 && t < SpaceSlashRig.FRAMES)) {
            right = left = null;
            return;
        }
        right = current.arm(t, false);
        left = current.arm(t, true);
    }

    @Override public Vec3f get3DTransform(String bone, TransformType type, float partial, Vec3f base) {
        if (type != TransformType.ROTATION && type != TransformType.POSITION) return base;
        boolean offhand = "leftArm".equals(bone);
        if (!offhand && !"rightArm".equals(bone)) return base;
        setupAnim(partial);
        var arm = offhand ? left : right;
        if (arm == null) return base;
        var v = type == TransformType.ROTATION ? arm.rotation() : arm.position();
        return new Vec3f((float)v.x(), (float)v.y(), (float)v.z());
    }
}
