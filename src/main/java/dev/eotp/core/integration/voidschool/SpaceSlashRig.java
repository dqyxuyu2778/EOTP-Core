package dev.eotp.core.integration.voidschool;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;

/** The approved ice-sword performance as indexed local geometry and Blockbench bone tracks. */
final class SpaceSlashRig {
    interface Sink {
        void beginPass(int material);
        void vertex(float x, float y, float z, int argb, float u, float v);
    }

    static final int FRAMES = 524;
    private static final double RADIANS = Math.PI / 180;
    private static final int MAX_BONES = 2048;
    private static final int MAX_KEYS = 200_000;
    private static final int MAX_VERTICES = 160_000;
    private static final int MAX_QUADS = 100_000;

    private record Track(float[] keys, float[] values) {
        void sample(float time, double[] dst, int offset, double fallback) {
            int length = keys.length;
            if (length == 0) {
                dst[offset] = dst[offset + 1] = dst[offset + 2] = fallback;
                return;
            }
            int lo = 0;
            int hi = length;
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (time >= keys[mid]) lo = mid + 1;
                else hi = mid;
            }
            int left = Math.max(0, lo - 1);
            int right = Math.min(lo, length - 1);
            double t = left == right ? 0 : (time - (double) keys[left]) / (keys[right] - (double) keys[left]);
            for (int axis = 0; axis < 3; axis++) {
                double a = values[left * 3 + axis];
                dst[offset + axis] = a + (values[right * 3 + axis] - a) * t;
            }
        }
    }

    private static final class Faces {
        final char[] indices;
        final int[] colors;
        final char[] uv;
        Faces(int count, boolean glow) {
            indices = new char[count * 4];
            colors = new int[count];
            uv = glow ? new char[count * 8] : null;
        }

        void emit(Sink sink, float[] points) {
            for (int face = 0; face < colors.length; face++) {
                int color = colors[face];
                for (int corner = face * 4; corner < face * 4 + 4; corner++) {
                    int i = indices[corner] * 3;
                    float u = uv == null ? .5f : uv[corner * 2] / 65535f;
                    float v = uv == null ? .5f : uv[corner * 2 + 1] / 65535f;
                    sink.vertex(points[i], points[i + 1], points[i + 2], color, u, v);
                }
            }
        }
    }

    private static final class Bone {
        final int parent;
        final float[] origin;
        final Track[] tracks;
        final float[] vertices, posed;
        final double[] world = new double[12];
        final Faces[] passes;
        boolean visible;
        Bone(int parent, float[] origin, Track[] tracks, float[] vertices, Faces[] passes) {
            this.parent = parent;
            this.origin = origin;
            this.tracks = tracks;
            this.vertices = vertices;
            this.passes = passes;
            posed = new float[vertices.length];
        }

        void poseVertices() {
            for (int j = 0; j < vertices.length; j += 3) {
                double x = vertices[j], y = vertices[j + 1], z = vertices[j + 2];
                // The original export placed the caster at x=61 and reversed both horizontal axes.
                posed[j] = (float) ((61 - (world[0] * x + world[1] * y + world[2] * z + world[3])) / 16);
                posed[j + 1] = (float) ((world[4] * x + world[5] * y + world[6] * z + world[7]) / 16);
                posed[j + 2] = (float) (-(world[8] * x + world[9] * y + world[10] * z + world[11]) / 16);
            }
        }
    }

    private final Bone[] bones;
    private final int[] sockets = new int[3];
    // Root, blade and sheath indices are emitted from the same edited Blockbench file.
    SpaceSlashField.P point(float f, int slot, double x, double y, double z) {
        float t = Math.clamp(f, 0, FRAMES-1);
        if (sampledTime != t) evaluate(t);
        var w = bones[sockets[slot]].world;
        return new SpaceSlashField.P(
                (61 - (w[0]*x + w[1]*y + w[2]*z + w[3])) / 16,
                (w[4]*x + w[5]*y + w[6]*z + w[7]) / 16,
                -(w[8]*x + w[9]*y + w[10]*z + w[11]) / 16);
    }

    // Both hands come from the very same animated joints as the ice sword, including
    // the sub-tick sweep into the sheath. Coordinates below are in vanilla model pixels.
    record Arm(SpaceSlashField.P rotation, SpaceSlashField.P position) {}

    Arm arm(float time, boolean left) {
        int forearm = sockets[left ? 2 : 1];
        int upper = bones[forearm].parent;
        if (upper < 0) return null; // An older imprint rig only contained motion echoes.
        float t = Math.clamp(time, 0, FRAMES-1);
        if (t != sampledTime) evaluate(t);
        if (!bones[forearm].visible) return null;
        var base = bones[sockets[0]].world;
        var shoulder = bones[upper].world;
        var fore = bones[forearm].world;
        // Local wrist is five pixels below the elbow. The player mesh faces -Z with Y down.
        double x = fore[3] - 5*fore[1], y = fore[7] - 5*fore[5], z = fore[11] - 5*fore[9];
        var axis = new SpaceSlashField.P(z - shoulder[11], shoulder[7] - y, x - shoulder[3]).unit();
        var angles = new SpaceSlashField.P(Math.asin(Math.clamp(axis.z(), -1, 1)), 0,
                Math.atan2(-axis.x(), axis.y()));
        // X/Z are already applied to the player by the original spell. Preserve its vertical crouch.
        var hand = new SpaceSlashField.P(z - base[11], 24 - y, x - base[3]);
        return new Arm(angles, hand.move(axis, -10));
    }

    private final int[] active;
    private final double[] sample = new double[9], local = new double[12];
    private int activeCount;
    private float sampledTime = Float.NaN;

    SpaceSlashRig(InputStream compressed) throws IOException {
        try (var in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(compressed)))) {
            if (in.readInt() != 0x534c5232 || in.readUnsignedShort() != FRAMES)
                throw new IOException("Invalid Space Slash rig or duration");
            int count = in.readUnsignedShort();
            if (count == 0 || count > MAX_BONES) throw new IOException("Invalid Space Slash bone count");
            bones = new Bone[count];
            active = new int[count];
            int allKeys = 0, allVertices = 0, allQuads = 0;
            for (int i = 0; i < count; i++) {
                int parent = in.readShort();
                if (parent < -1 || parent >= i) throw new IOException("Invalid Space Slash bone parent");
                float[] origin = floats(in, 3);
                Track[] tracks = new Track[3];
                for (int channel = 0; channel < tracks.length; channel++) {
                    int n = in.readUnsignedShort();
                    allKeys += n;
                    if (allKeys > MAX_KEYS) throw new IOException("Too many Space Slash keyframes");
                    float[] keys = new float[n], values = new float[n * 3];
                    for (int key = 0; key < n; key++) {
                        keys[key] = finite(in);
                        if (key > 0 && keys[key] < keys[key - 1])
                            throw new IOException("Unordered Space Slash keyframes");
                        for (int axis = 0; axis < 3; axis++) values[key * 3 + axis] = finite(in);
                    }
                    tracks[channel] = new Track(keys, values);
                }
                int nv = in.readUnsignedShort();
                allVertices += nv;
                if (allVertices > MAX_VERTICES) throw new IOException("Too many Space Slash vertices");
                float[] vertices = floats(in, nv * 3);
                int nq = in.readUnsignedShort();
                allQuads += nq;
                if (allQuads > MAX_QUADS) throw new IOException("Too many Space Slash faces");
                bones[i] = new Bone(parent, origin, tracks, vertices, faces(in, nv, nq));
            }
            for (int i = 0; i < sockets.length; i++) {
                sockets[i] = in.readUnsignedShort();
                if (sockets[i] >= count) throw new IOException("Invalid Space Slash socket");
            }
            if (in.read() != -1) throw new IOException("Trailing Space Slash rig data");
        }
    }

    private static float finite(DataInputStream in) throws IOException {
        float f = in.readFloat();
        if (!Float.isFinite(f)) throw new IOException("Nonfinite Space Slash coordinate");
        return f;
    }

    private static float[] floats(DataInputStream in, int size) throws IOException {
        float[] v = new float[size];
        for (int i = 0; i < size; i++) v[i] = finite(in);
        return v;
    }

    private static Faces[] faces(DataInputStream in, int nv, int nq) throws IOException {
        int[] counts = new int[2], colors = new int[nq];
        char[] indices = new char[nq * 4], uv = new char[nq * 8];
        byte[] materials = new byte[nq];
        for (int f = 0; f < nq; f++) {
            int material = in.readUnsignedByte();
            if (material > 1) throw new IOException("Unknown Space Slash material");
            materials[f] = (byte) material;
            counts[material]++;
            colors[f] = Integer.rotateRight(in.readInt(), 8);
            for (int j = 0; j < 4; j++) {
                char index = in.readChar();
                if (index >= nv) throw new IOException("Space Slash vertex index out of bounds");
                indices[f * 4 + j] = index;
            }
            if (material == 1)
                for (int j = 0; j < 8; j++) uv[f * 8 + j] = in.readChar();
        }
        Faces[] groups = {new Faces(counts[0], false), new Faces(counts[1], true)};
        int[] next = new int[2];
        for (int f = 0; f < nq; f++) {
            int m = materials[f];
            Faces group = groups[m];
            int index = next[m]++;
            group.colors[index] = colors[f];
            System.arraycopy(indices, f * 4, group.indices, index * 4, 4);
            if (m == 1) System.arraycopy(uv, f * 8, group.uv, index * 8, 8);
        }
        return groups;
    }

    /** Called on the render thread. Both material passes share the same evaluated bone pose. */
    void draw(float time, Sink sink) {
        if (!(time >= 0 && time < FRAMES)) return;
        time = Math.min(time, FRAMES - 1);
        if (time != sampledTime) evaluate(time);
        for (int pass = 0; pass < 2; pass++) {
            boolean begun = false;
            for (int j = 0; j < activeCount; j++) {
                Bone b = bones[active[j]];
                Faces faces = b.passes[pass];
                if (faces.colors.length == 0) continue;
                if (!begun) {
                    sink.beginPass(pass == 0 ? 0 : 2);
                    begun = true;
                }
                faces.emit(sink, b.posed);
            }
        }
    }

    private void evaluate(float time) {
        activeCount = 0;
        for (int index = 0; index < bones.length; index++) {
            Bone b = bones[index];
            Bone parent = b.parent >= 0 ? bones[b.parent] : null;
            if (parent != null && !parent.visible) {
                b.visible = false;
                continue;
            }
            b.tracks[2].sample(time, sample, 6, 1);
            b.visible = Math.max(sample[6], Math.max(sample[7], sample[8])) > .0001;
            if (!b.visible) continue;
            b.tracks[0].sample(time, sample, 0, 0);
            b.tracks[1].sample(time, sample, 3, 0);
            composeLocal(b.origin);
            if (parent == null) System.arraycopy(local, 0, b.world, 0, 12);
            else composeWorld(parent.world, local, b.world);
            if (b.vertices.length > 0) {
                b.poseVertices();
                active[activeCount++] = index;
            }
        }
        sampledTime = time;
    }

    private void composeLocal(float[] origin) {
        double x = sample[3] * RADIANS, y = sample[4] * RADIANS, z = sample[5] * RADIANS;
        double u = Math.sin(x), v = Math.sin(y), w = Math.sin(z);
        double cx = Math.cos(x), cy = Math.cos(y), cz = Math.cos(z);
        double sx = sample[6], sy = sample[7], sz = sample[8];
        local[0] = cz * cy * sx; local[1] = (cz * v * u - w * cx) * sy;
        local[2] = (cz * v * cx + w * u) * sz; local[3] = origin[0] + sample[0];
        local[4] = w * cy * sx; local[5] = (w * v * u + cz * cx) * sy;
        local[6] = (w * v * cx - cz * u) * sz; local[7] = origin[1] + sample[1];
        local[8] = -v * sx; local[9] = cy * u * sy; local[10] = cy * cx * sz;
        local[11] = origin[2] + sample[2];
    }

    private static void composeWorld(double[] p, double[] m, double[] out) {
        for (int i = 0; i < 12; i += 4) {
            double a = p[i], b = p[i + 1], c = p[i + 2];
            out[i] = a * m[0] + b * m[4] + c * m[8];
            out[i + 1] = a * m[1] + b * m[5] + c * m[9];
            out[i + 2] = a * m[2] + b * m[6] + c * m[10];
            out[i + 3] = a * m[3] + b * m[7] + c * m[11] + p[i + 3];
        }
    }
}
