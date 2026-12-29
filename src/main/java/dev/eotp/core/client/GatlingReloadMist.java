package dev.eotp.core.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eotp.core.client.fx.LiveInk;
import static dev.eotp.core.client.fx.LiveInk.Family.FIREARM;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

final class GatlingReloadMist {
    private static final Set<String> BONES = Set.of("feed_mouth", "lid", "left_arm", "reload_round_2", "magazine");
    private final Map<String, Matrix4f> anchors = new HashMap<>();

    boolean uses(String name) { return BONES.contains(name); }
    void reset() { anchors.clear(); }
    void capture(String name, Matrix4f matrix) { anchors.put(name, new Matrix4f(matrix)); }

    private Vector3f point(String bone, float x, float y, float z) {
        return anchors.get(bone).transformPosition(new Vector3f(x, y, z));
    }

    private static Vector3f offset(Vector3f point, float scale, float x, float y, float z) {
        return new Vector3f(point).add(x * scale, y * scale, z * scale);
    }

    void draw(MultiBufferSource buffers, float seconds) {
        if (!((seconds > .14f && seconds < 1.57f) || (seconds > 2.10f && seconds < 2.82f))
                || !anchors.keySet().containsAll(BONES)) return;
        var mouth = point("feed_mouth", 0, 0, 0);
        float unit = anchors.get("feed_mouth").getScale(new Vector3f()).x;
        var out = FIREARM.draw(buffers,15,0,seconds);
        if (seconds < .70f) {
            var lid = point("lid", 0, .8f / 16, -15.4f / 16);
            var a = new Vector3f(mouth).lerp(lid, .18f);
            for (int i = 0; i < 2; i++) {
                int side = i == 0 ? 1 : -1;
                stroke(out, seconds, .15f+i*.08f, .65f+i*.045f, a,
                        offset(a,unit,.14f*side,.09f,-.02f), offset(a,unit,-.08f*side,.22f,-.07f),
                        offset(a,unit,.09f*side,.33f-i*.06f,-.08f), unit*(.037f-i*.014f), .94f, i*2);
            }
        } else if (seconds < 1.57f) {
            var palm = point("left_arm", 0, 0, 0);
            var fan = point("reload_round_2", 0, 0, 0);
            for (int i = 0; i < 2; i++)
                stroke(out, seconds,.70f+i*.115f,1.46f+i*.09f, offset(palm,unit,-.23f,.018f,.025f),
                        offset(palm,unit,-.47f,.42f-i*.09f,-.03f), offset(fan,unit,-.22f,.38f-i*.10f,-.06f),
                        offset(fan,unit,.09f,-.035f,-.01f), unit*(.085f-i*.041f),.96f-i*.14f,2+i);
        } else {
            // Two round positions at 2.12 s in the approved clip, relative to the magazine pivot.
            for (int i = 0; i < 2; i++) {
                var a = point("magazine", (i==0 ? -22.18f : -23.16f)/16,
                        (i==0 ? 3.84f : -6.13f)/16, -10.5f/16);
                stroke(out,seconds,2.10f+i*.10f,2.72f+i*.085f,a,offset(a,unit,.12f-i*.13f,.26f-i*.43f,.01f),
                        offset(mouth,unit,-.28f,.26f-i*.35f,-.06f),mouth,unit*(.085f-i*.015f),.97f,2.6f*i);
            }
        }
    }

    private static float ease(float x) {
        x = Math.clamp(x, 0f, 1f);
        return x*x*(3-2*x);
    }

    private static void stroke(VertexConsumer out, float sec, float start, float end,
                               Vector3f a, Vector3f b, Vector3f c, Vector3f d, float width, float opacity, float phase) {
        float age=(sec-start)/(end-start);
        if (age <= 0 || age >= 1) return;
        float lo=ease((age-.37f)/.63f), hi=ease(age/.62f);
        if (hi-lo < .008f) return;
        var center=new Vector3f();
        var tangent=new Vector3f();
        var normal=new Vector3f();
        var left=new Vector3f();
        var right=new Vector3f();
        var lastLeft=new Vector3f();
        var lastRight=new Vector3f();
        for (int i=0; i<=30; i++) {
            float q=i/30f, u=lo+(hi-lo)*q, v=1-u;
            center.set(a).mul(v*v*v).fma(3*v*v*u,b).fma(3*v*u*u,c).fma(u*u*u,d);
            tangent.set(a).mul(-3*v*v).fma(3*v*v-6*v*u,b).fma(6*v*u-3*u*u,c).fma(3*u*u,d);
            tangent.cross(center,normal);
            normal.div(Math.max(.0001f,normal.length()));
            float taper=(float)Math.pow(Math.max(0,Math.sin(Math.PI*q)),.6);
            float ripple=(float)(.12*Math.sin(9*u+phase+age*3)+.055*Math.sin(27*u-age*4));
            float radius=width*(.12f+.88f*taper)*(1+ripple);
            center.fma(width*.23f*taper*(float)Math.sin(11*u+phase-age*3),normal);
            left.set(center).fma(-radius,normal);
            right.set(center).fma(radius,normal);
            if (i>0) {
                vertex(out,lastLeft,(i-1)/30f,0,opacity);
                vertex(out,left,q,0,opacity);
                vertex(out,right,q,1,opacity);
                vertex(out,lastRight,(i-1)/30f,1,opacity);
            }
            lastLeft.set(left);
            lastRight.set(right);
        }
    }

    private static void vertex(VertexConsumer out, Vector3f pos, float u, float v, float opacity) {
        out.addVertex(pos.x,pos.y,pos.z).setUv(u,v).setColor(255,255,255,Math.round(255*opacity));
    }
}
