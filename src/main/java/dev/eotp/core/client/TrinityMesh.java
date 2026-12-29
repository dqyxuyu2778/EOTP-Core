package dev.eotp.core.client;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The exact mesh stream is also consumed by the headless verification harness. */
final class TrinityMesh {
    record Part(int bone, int tex, float[] verts) {}
    interface Sink {
        void vertex(float x, float y, float z, float u, float v, int shade,
                    float nx, float ny, float nz);
    }
    final int bone, texture;
    private final float[] vertices, normals;

    private final float centerX, centerY, centerZ;
    boolean glass() { return texture >= 2 && texture <= 5; }

    // Separate materials have separate buffers. Submit the rear blade first.
    // Four fixed shards use a bit mask so no list or comparator is built per draw.
    static int farthest(TrinityMesh[] panes, Matrix4f[] bones, int used) {
        int pick = -1;
        float far = Float.POSITIVE_INFINITY;
        for (int i = 0; i < panes.length; i++) {
            if ((used & (1 << i)) != 0) continue;
            var q = panes[i];
            Matrix4f p = bones[q.bone];
            if (!visible(p)) continue;
            float z = p.m02()*q.centerX + p.m12()*q.centerY + p.m22()*q.centerZ + p.m32();
            if (z < far) { pick = i; far = z; }
        }
        return pick;
    }

    TrinityMesh(Part p) {
        bone = p.bone;
        texture = p.tex;
        vertices = p.verts;
        if (vertices.length % 18 != 0) throw new IllegalArgumentException("Incomplete trinity triangle");
        normals = new float[vertices.length / 6];
        float x=0f, y=0f, z=0f;
        for (int j=0; j<vertices.length; j+=6) {
            x+=vertices[j]; y+=vertices[j+1]; z+=vertices[j+2];
        }
        float scale = 6f/vertices.length;
        centerX=x*scale; centerY=y*scale; centerZ=z*scale;
        var a = new Vector3f();
        var b = new Vector3f();
        for (int i = 0, k = 0; i < vertices.length; i += 18, k += 3) {
            var v = vertices;
            a.set(v[i+6]-v[i], v[i+7]-v[i+1], v[i+8]-v[i+2]);
            b.set(v[i+12]-v[i], v[i+13]-v[i+1], v[i+14]-v[i+2]);
            a.cross(b);
            if (a.lengthSquared() < 1e-16f) continue;
            a.normalize();
            normals[k] = a.x;
            normals[k+1] = a.y;
            normals[k+2] = a.z;
        }
    }

    static boolean visible(Matrix4f pose) {
        return Math.abs(pose.determinant3x3()) > 1e-14f;
    }

    void emit(Matrix4f pose, Sink sink) {
        emit(pose, 0, sink);
    }

    void emit(Matrix4f pose, float charge, Sink sink) {
        if (!visible(pose)) return;
        Matrix3f normal = pose.normal(new Matrix3f());
        Vector3f n = new Vector3f(), p = new Vector3f();
        var v = vertices;
        // Reflections change the winding but must keep the exterior faces.
        boolean flip=glass() && pose.determinant3x3()<0;
        for (int j = 0, k = 0; j < v.length; j += 18, k += 3) {
            n.set(normals[k], normals[k+1], normals[k+2]);
            if (n.lengthSquared() == 0) continue;
            // Inverse transpose also handles mirrored hands. Crossing two already
            // mirrored edges would reverse all lighting on the left-hand model.
            n.mul(normal).normalize();
            // A light-guiding crystal shares some of the sky-facing light between
            // its facets. Keep the chromatic planes readable in a roll without
            // disabling the native lightmap. The visible facet is sampled once.
            if (texture >= 2 && texture <= 5) {
                float up = .66f + .24f * Math.max(0, n.y);
                up += charge * (.94f - up) * .78f;
                float r2 = n.x * n.x + n.z * n.z;
                if (r2 > .00001f) {
                    float gain = (float) Math.sqrt((1f - up * up) / r2);
                    n.set(n.x * gain, up, n.z * gain);
                } else n.set(0f, 1f, 0f);
            }
            // Minecraft entity materials use quads. Repeat only the last corner.
            for (int i = 0; i < 4; i++) {
                int corner = Math.min(i, 2);
                int h = j + (flip && corner>0 ? 3-corner : corner)*6;
                pose.transformPosition(v[h], v[h+1], v[h+2], p);
                int shade = Math.clamp(Math.round(v[h+5] * 255), 0, 255);
                if (charge > 0) shade += Math.round((255 - shade) * charge * .55f);
                sink.vertex(p.x, p.y, p.z, v[h+3], v[h+4], shade, n.x, n.y, n.z);
            }
        }
    }
}
