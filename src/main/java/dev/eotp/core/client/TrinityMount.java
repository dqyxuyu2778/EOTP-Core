package dev.eotp.core.client;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Local weapon space is in rig pixels. The source tracks are global transforms, not
 * parent-relative channels. Bones 9 and 3 are the frame and the independent cylinder.
 * This class intentionally has no game dependencies so verification can run headless.
 */
final class TrinityMount {
    static final int FRAME = 9, CYLINDER = 3, FIRING_ARM = 10, SUPPORT_ARM = 11;
    static final float GX = 6.3f, GY = -3.9f;
    static final float PALM_X = .05f, PALM_Y = 1.05f, PALM_Z = .35f;
    static final float HAND_Y = -1.25f / 16, HAND_Z = .5f / 16;
    static final float THIRD_SCALE = .0385f;

    private final Matrix4f camera, inverseRest;

    TrinityMount(float[] clip, float[] rest) {
        // The export baked its own 16:9 projection into clip. Strip that perspective,
        // retaining the authored camera axes. Minecraft supplies the only projection.
        float sx = 1f / new Vector3f(clip[0], clip[4], clip[8]).length();
        float sy = 1f / new Vector3f(clip[1], clip[5], clip[9]).length();
        camera = new Matrix4f(
                sx * clip[0], sy * clip[1], -clip[3], 0,
                sx * clip[4], sy * clip[5], -clip[7], 0,
                sx * clip[8], sy * clip[9], -clip[11], 0,
                sx * clip[12], sy * clip[13], -clip[15], 1);
        inverseRest = new Matrix4f().set(rest, FRAME * 16).invertAffine();
    }

    private static Matrix4f sample(float[] lo, float[] hi, int bone, float t) {
        Matrix4f a = new Matrix4f().set(lo, bone * 16);
        if (t == 0 || lo == hi) return a;
        return mix(a, new Matrix4f().set(hi, bone * 16), t);
    }

    private static Matrix4f mix(Matrix4f a, Matrix4f b, float t) {
        if (t <= 0) return a;
        if (t >= 1) return b;
        // Scale-to-zero is an authored visibility channel on the helper hand, rounds
        // and crystals. Never normalize a singular transform or invert a hidden bone.
        float sa = a.getScale(new Vector3f()).x;
        float sb = b.getScale(new Vector3f()).x;
        if (sa < 1e-5f || sb < 1e-5f || a.determinant3x3() <= 0 || b.determinant3x3() <= 0)
            return a.lerp(b, t);
        var rotation = a.getUnnormalizedRotation(new Quaternionf())
                .slerp(b.getUnnormalizedRotation(new Quaternionf()), t).normalize();
        var scale = a.getScale(new Vector3f()).lerp(b.getScale(new Vector3f()), t);
        var shift = a.getTranslation(new Vector3f()).lerp(b.getTranslation(new Vector3f()), t);
        return a.translationRotateScale(shift, rotation, scale);
    }

    static Vector3f grip(Matrix4f body) {
        return body.transformPosition(new Vector3f(GX, GY, 0));
    }

    private static void anchor(Matrix4f bone, float x, float y, float z, Vector3f target) {
        Vector3f delta = target.sub(bone.transformPosition(new Vector3f(x, y, z)), new Vector3f());
        bone.translateLocal(delta.x, delta.y, delta.z);
    }

    // Bind a vanilla arm (pixels/16, positive Y down, pivot already cleared) into
    // the fist-first arm bones in this rig. Native slim geometry supplies the width.
    static Matrix4f skin(Matrix4f arm, boolean mirrored, boolean rightArm, boolean slim) {
        float x = (rightArm ? 1f : -1f) * (slim ? .5f : 1f);
        return new Matrix4f(arm).scale((mirrored ? 1f : -1f) * (slim ? 4f / 3f : 1f), -1f, 1f)
                .translate(x, -10, 0).scale(16);
    }

    private static float smooth(float lo, float hi, float x) {
        float a = Math.clamp((x - lo) / (hi - lo), 0f, 1f);
        return a * a * (3f - 2f * a);
    }

    /** One playback per occupied hand. Times are game ticks, the authored clips are 60 fps. */
    static final class Playback {
        private double drawn = Double.NEGATIVE_INFINITY, fired = Double.NEGATIVE_INFINITY;
        private float[] origin;

        void equip(double now) {
            drawn = now;
            fired = Double.NEGATIVE_INFINITY;
            origin = null;
        }

        void reload() {
            // Neither an interrupted draw nor an old shot may resume after a reload.
            equip(Double.NEGATIVE_INFINITY);
        }

        void fire(double now, float[][] track) {
            float elapsed = (float) ((now - fired) * 3);
            if (elapsed >= 0 && elapsed < track.length - 1) {
                // A legal 5-tick refire cuts the previous recoil at frame 15. Carry
                // its LOCAL pose, never a world or view matrix from another frame.
                var previous = samplePose(track, elapsed, origin);
                origin = new float[track[0].length];
                for (int i = 0; i < previous.length; ++i) previous[i].get(origin, i * 16);
            } else {
                origin = null;
            }
            drawn = Double.NEGATIVE_INFINITY;
            fired = now;
        }

        Action at(double now, int lastDrawFrame, int fireLength) {
            float f = (float) (Math.max(0, now - fired) * 3);
            if (f < fireLength) return new Action("fire", f, origin);
            float draw = (float) (Math.max(0, now - drawn) * 3);
            return new Action("equip", Math.min(lastDrawFrame, draw), null);
        }
    }

    record Action(String key, float frame, float[] origin) {}

    private static Matrix4f[] samplePose(float[][] track, float at, float[] origin) {
        int lo = (int) at, hi = Math.min(track.length - 1, lo + 1);
        var bones = new Matrix4f[track[lo].length / 16];
        // A follow-up must show the new impulse immediately. Only the residual
        // pose of the previous shot fades; a cross-fade of the whole clip swallows
        // the first wrist movement at five ticks. Use one rigid offset for the frame.
        float carry = origin == null ? 0 : 1 - smooth(0, 3.75f, at);
        Matrix4f offset = null;
        if (carry > 0) {
            var rest = new Matrix4f().set(track[0], FRAME * 16);
            var last = new Matrix4f().set(origin, FRAME * 16);
            offset = mix(rest, last, carry).mul(rest.invertAffine(new Matrix4f()), new Matrix4f());
        }
        for (int i = 0; i < bones.length; i++) {
            var bone = sample(track[lo], track[hi], i, at - lo);
            if (offset == null) bones[i] = bone;
            else if (at <= 0) bones[i] = new Matrix4f().set(origin, i * 16);
            else if (i <= FRAME) bones[i] = offset.mul(bone, new Matrix4f());
            else bones[i] = mix(bone, new Matrix4f().set(origin, i * 16), carry);
        }
        return bones;
    }

    // Keep ironwork and player skin in scene lighting. 0xF0 is the packed block light byte.
    static int light(int texture, int scene) {
        return texture >= 2 && texture <= 5 && (scene & 0xff) < (7 << 4)
                ? (scene & ~0xff) | (7 << 4) : scene;
    }

    // In the open phase the four stones conduct the rim light back into the facets.
    // Outside reload, gun metal, ammunition, player skin and the old light floor stay intact.
    static float charge(int texture, float reloadFrame) {
        if (texture < 2 || texture > 5 || reloadFrame <= 28 || reloadFrame >= 86) return 0;
        float spun = smooth(28f, 43f, reloadFrame) * (1 - smooth(70f, 86f, reloadFrame));
        return spun * (.83f + .17f * (float)Math.cos(.36f * (reloadFrame - 48f) + 1.57f * (texture-2)));
    }

    static int crystalLight(int texture, int scene, float value) {
        int base = light(texture, scene);
        if (value <= 0) return base;
        int block = Math.max(base & 255, (7 + Math.round(value * 8)) << 4);
        return (base & ~255) | block;
    }

    private Matrix4f base(Matrix4f parent, boolean first, boolean left, boolean held, Matrix4f body) {
        Matrix4f base = new Matrix4f(parent);
        if (first) {
            base.scale((left ? -1f : 1f) / 32f, 1f / 32f, 1f / 32f)
                    // Align the exposed V sight, the front split and the palm at rest.
                    // Apply a single rigid transform to the whole shot so the body,
                    // open cylinder and independent shards keep their authored paths.
                    .translate(-5.71f, 3.62f, 12.45f)
                    .rotateXYZ(-.140f, -.181f, .118f).mul(camera);
        } else if (held) {
            // parent is the native ItemInHandLayer socket after cancelling the
            // ItemRenderer half-block centering. PlayerModel already handles slim.
            Matrix4f relative = new Matrix4f(inverseRest);
            Vector3f contact = grip(body);
            anchor(relative, contact.x, contact.y, contact.z, new Vector3f());
            base.translate(0, HAND_Y, HAND_Z)
                    .scale(left ? -THIRD_SCALE : THIRD_SCALE, THIRD_SCALE, THIRD_SCALE)
                    .rotateY(-(float)Math.PI / 2f).mul(relative);
        } else {
            // A display stand or GUI shows the authored model, never the hand camera.
            base.scale(.026f).rotateY((float)Math.toRadians(-18))
                    .translate(5f, 1.5f, 0).mul(inverseRest);
        }
        return base;
    }

    Matrix4f initialBore(Matrix4f parent, float[] origin, boolean first, boolean left) {
        var body = new Matrix4f().set(origin, FRAME * 16);
        return base(parent, first, left, true, body).mul(body);
    }

    Matrix4f[] pose(Matrix4f parent, float[][] track, float frame,
                    boolean first, boolean left, boolean slim, boolean held) {
        return pose(parent, track, frame, first, left, slim, held, null);
    }

    Matrix4f[] pose(Matrix4f parent, float[][] track, float frame,
                    boolean first, boolean left, boolean slim, boolean held, float[] origin) {
        float at = Math.clamp(frame, 0f, (float)(track.length - 1));
        Matrix4f[] bones = samplePose(track, at, origin);
        Matrix4f base = base(parent, first, left, held, bones[FRAME]);
        if (first) {
            // The gun is authoritative. Preserve the arm rotation, and pin a point
            // inside the hand, not its corner, to the animated grip on every frame.
            if (slim) {
                bones[FIRING_ARM].scale(.75f, 1f, 1f);
                bones[SUPPORT_ARM].scale(.75f, 1f, 1f);
            }
            anchor(bones[FIRING_ARM], PALM_X, PALM_Y, PALM_Z, grip(bones[FRAME]));
            // Only the 154-sample reload has a round bundle. At the wider vanilla
            // projection the helper's forearm eclipses it during the lift. Slide
            // the helper in authored view space, before mirroring or camera bob.
            if (track.length == 154 && at > 43 && at < 84) {
                float dx = -6.4f * smooth(43, 50, at) * (1 - smooth(75, 84, at));
                bones[SUPPORT_ARM].translateLocal(camera.m00() * dx, camera.m10() * dx, camera.m20() * dx);
            }
            // During the final seating stroke the helper follows the outside of
            // the trigger hand. Do this before mirroring, so either hand can fire.
            if (track.length == 154 && at > 98 && at < 142) {
                float dz = -3.5f * smooth(98, 109, at) * (1 - smooth(134, 142, at));
                Matrix4f arm = bones[FIRING_ARM];
                bones[SUPPORT_ARM].translateLocal(arm.m20() * dz, arm.m21() * dz, arm.m22() * dz);
            }
        }
        for (Matrix4f bone : bones) base.mul(bone, bone);
        return bones;
    }
}
