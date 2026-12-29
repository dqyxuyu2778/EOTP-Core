package dev.eotp.core.integration.holy;

import org.joml.Matrix4fc;
import org.joml.Vector3f;

/**
 * Section and pose data from the authored Blockbench strips. Only the knots and
 * emission axis survive. No line of sight enters the profile or its rotation.
 */
public final class AetherBeamMesh {
    private final float[] knots;
    private final Vector3f head, tip;
    private final float radius;
    private final int segments;

    public static final AetherBeamMesh TRACKING = new AetherBeamMesh(new Vector3f(), new Vector3f(0, 1, 0),
            new float[] {0, .15f, 0, 1, .20f, 0});

    private AetherBeamMesh(Vector3f head, Vector3f tip, float[] knots) {
        this.head = head;
        this.tip = tip;
        this.knots = knots;
        segments = knots.length / 3 - 1;
        float r = 0;
        for (int i = 0; i <= segments; i++) r = Math.max(r, knots[3*i+1] + Math.abs(knots[3*i+2]));
        radius = r;
    }

    private static Vector3f center(float[] v, int a, int b) {
        return new Vector3f((v[a]+v[b])*.5f, (v[a+1]+v[b+1])*.5f, (v[a+2]+v[b+2])*.5f);
    }

    public static AetherBeamMesh fromStrip(float[] v) {
        if (v.length == 0 || v.length % 20 != 0 || v.length > 12 * 20)
            throw new IllegalArgumentException("Invalid Aether beam cross sections");
        int n = v.length / 20;
        Vector3f first = center(v, 0, 15), last = center(v, v.length-15, v.length-10);
        if (Math.abs(first.y - last.y) < 1e-6f) throw new IllegalArgumentException("Empty Aether beam");
        float[] profile = new float[3*(n+1)];
        for (int i = 0; i <= n; i++) {
            int a = i == n ? v.length-15 : i*20;
            int b = i == n ? v.length-10 : a+15;
            Vector3f p = center(v,a,b);
            float t = (p.y - first.y)/(last.y - first.y);
            if (i > 0 && t <= profile[i*3-3]) throw new IllegalArgumentException("Aether beam knot order");
            profile[i*3] = t;
            profile[i*3+1] = .5f * Math.abs(v[a]-v[b]);
            profile[i*3+2] = p.x - (first.x + t*(last.x-first.x));
        }
        return new AetherBeamMesh(first, last, profile);
    }

    public void enqueue(AetherVolume volume, Matrix4fc pose, int brush, double seconds, int slot) {
        float scale = (float)Math.sqrt(pose.m00()*pose.m00()+pose.m01()*pose.m01()+pose.m02()*pose.m02());
        if (scale * radius < .0001f) return;
        Vector3f start = new Vector3f(head).mulPosition(pose);
        Vector3f end = new Vector3f(tip).mulPosition(pose);
        Vector3f across = new Vector3f(pose.m00(),pose.m01(),pose.m02());
        if (brush == 9) {
            // The disc is a facing sprite. Its original drawing offset must never
            // rotate the gamma strike around the victim when the observer moves.
            start.x = end.x = volume.anchorX;
            start.z = end.z = volume.anchorZ;
            across.set(1,0,0);
        }
        Vector3f axis = new Vector3f(end).sub(start);
        float length = axis.length();
        if (length < .0001f || !Float.isFinite(length)) return;
        axis.div(length);
        across.fma(-axis.dot(across),axis);
        if (across.lengthSquared() < 1e-12f) return;
        across.normalize();
        volume.add(new AetherVolume.Shaft(start,end,axis,across,length,knots,segments,scale,radius*scale,
                brush,(float)seconds,slot));
    }
}
