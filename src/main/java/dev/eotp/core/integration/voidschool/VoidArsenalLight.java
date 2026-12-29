package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;

/** Additive, untextured geometry shared by the opening flash, firing star and trail. */
final class VoidArsenalLight {
    static int tint(int rgb, double alpha) {
        return ((int)(255 * Math.clamp(alpha, 0, 1)) << 24) | (rgb & 0xffffff);
    }

    static void star(VertexConsumer out, PoseStack stack, float rx, float ry, float z, int rgb, float power) {
        for (int i=0; i<8; i++) {
            double angle = i * Math.PI / 4;
            float x=(float)Math.cos(angle), y=(float)Math.sin(angle);
            float reach=(i & 1)==0 ? 1 : .61f;
            float width=.135f;
            vertex(out,stack,0,0,z,tint(rgb,power));
            vertex(out,stack,-y*rx*width,x*ry*width,z,tint(rgb,power));
            vertex(out,stack,x*rx*reach,y*ry*reach,z,tint(rgb,power*.84));
            vertex(out,stack,y*rx*width,-x*ry*width,z,tint(rgb,power));
        }
    }

    static void glow(VertexConsumer out, PoseStack stack, float rx, float ry, float z, int rgb, float power) {
        for (int i=0;i<12;i++) {
            double a=2*Math.PI*i/12, b=2*Math.PI*(i+1)/12;
            // Duplicate the centre vertex to submit a triangle through the native QUADS layer.
            vertex(out,stack,0,0,z,tint(rgb,power));
            vertex(out,stack,(float)Math.cos(a)*rx,(float)Math.sin(a)*ry,z,tint(rgb,0));
            vertex(out,stack,(float)Math.cos(b)*rx,(float)Math.sin(b)*ry,z,tint(rgb,0));
            vertex(out,stack,0,0,z,tint(rgb,power));
        }
    }

    static void vertex(VertexConsumer out, PoseStack stack, float x, float y, float z, int color) {
        out.addVertex(stack.last(),x,y,z).setColor(color);
    }

    static void ribbon(VertexConsumer out, PoseStack stack, Vec3 a, Vec3 b, Vec3 across,
                       double widthA, double widthB, int colorA, int colorB) {
        Vec3 da=across.scale(widthA), db=across.scale(widthB);
        worldVertex(out,stack,a.add(da),colorA);
        worldVertex(out,stack,a.subtract(da),colorA);
        worldVertex(out,stack,b.subtract(db),colorB);
        worldVertex(out,stack,b.add(db),colorB);
    }

    private static void worldVertex(VertexConsumer out, PoseStack stack, Vec3 pos, int color) {
        vertex(out,stack,(float)pos.x,(float)pos.y,(float)pos.z,color);
    }

    private VoidArsenalLight() {}
}
