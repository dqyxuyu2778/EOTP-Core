package dev.eotp.core.dimension.eden;

import net.minecraft.util.Mth;
import org.joml.Vector3f;
import java.util.function.Consumer;
import java.util.function.Function;

abstract class SDF { abstract float getDistance(float x, float y, float z); }

abstract class SDFUnary extends SDF {
    protected SDF source;
    SDFUnary setSource(SDF value) { source = value; return this; }
}

abstract class SDFBinary extends SDF {
    protected SDF sourceA, sourceB;
    SDFBinary setSourceA(SDF value) { sourceA = value; return this; }
    SDFBinary setSourceB(SDF value) { sourceB = value; return this; }
}

final class SDFCappedCone extends SDF {
    private float radius1;
    private float radius2;
    private float height;

    public SDFCappedCone setRadius1(float radius) {
        this.radius1 = radius;
        return this;
    }

    public SDFCappedCone setRadius2(float radius) {
        this.radius2 = radius;
        return this;
    }

    public SDFCappedCone setHeight(float height) {
        this.height = height;
        return this;
    }

    @Override
    public float getDistance(float x, float y, float z) {
        float qx = MHelper.length(x, z);
        float k2x = radius2 - radius1;
        float k2y = 2 * height;
        float cax = qx - MHelper.min(qx, (y < 0F) ? radius1 : radius2);
        float cay = Math.abs(y) - height;
        float mlt = Mth.clamp(
                MHelper.dot(radius2 - qx, height - y, k2x, k2y) / MHelper.dot(k2x, k2y, k2x, k2y),
                0F,
                1F
        );
        float cbx = qx - radius2 + k2x * mlt;
        float cby = y - height + k2y * mlt;
        float s = (cbx < 0F && cay < 0F) ? -1F : 1F;
        return s * (float) Math.sqrt(MHelper.min(MHelper.dot(cax, cay, cax, cay), MHelper.dot(cbx, cby, cbx, cby)));
    }
}

final class SDFSphere extends SDF {
    private float radius;

    public SDFSphere setRadius(float radius) {
        this.radius = radius;
        return this;
    }

    @Override
    public float getDistance(float x, float y, float z) {
        return MHelper.length(x, y, z) - radius;
    }
}

final class SDFScale extends SDFUnary {
    private float scale;

    public SDFScale setScale(float scale) {
        this.scale = scale;
        return this;
    }

    @Override
    public float getDistance(float x, float y, float z) {
        return source.getDistance(x / scale, y / scale, z / scale) * scale;
    }
}

final class SDFScale3D extends SDFUnary {
    private float x;
    private float y;
    private float z;

    public SDFScale3D setScale(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    @Override
    public float getDistance(float x, float y, float z) {
        return source.getDistance(x / this.x, y / this.y, z / this.z);
    }
}

final class SDFSmoothUnion extends SDFBinary {
    private float radius;

    public SDFSmoothUnion setRadius(float radius) {
        this.radius = radius;
        return this;
    }

    @Override
    public float getDistance(float x, float y, float z) {
        float a = this.sourceA.getDistance(x, y, z);
        float b = this.sourceB.getDistance(x, y, z);
        float h = Mth.clamp(0.5F + 0.5F * (b - a) / radius, 0F, 1F);
        return Mth.lerp(h, b, a) - radius * h * (1F - h);
    }
}

final class SDFUnion extends SDFBinary {
    @Override
    public float getDistance(float x, float y, float z) {
        float a = this.sourceA.getDistance(x, y, z);
        float b = this.sourceB.getDistance(x, y, z);
        return MHelper.min(a, b);
    }
}

final class SDFTranslate extends SDFUnary {
    float x;
    float y;
    float z;

    public SDFTranslate setTranslate(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    @Override
    public float getDistance(float x, float y, float z) {
        return source.getDistance(x - this.x, y - this.y, z - this.z);
    }
}

class SDFDisplacement extends SDFUnary {
    private final Vector3f pos = new Vector3f();
    private Function<Vector3f, Float> displace;

    public SDFDisplacement setFunction(Function<Vector3f, Float> displace) {
        this.displace = displace;
        return this;
    }

    @Override
    public float getDistance(float x, float y, float z) {
        pos.set(x, y, z);
        return this.source.getDistance(x, y, z) + displace.apply(pos);
    }
}

final class SDFCoordModify extends SDFUnary {
    private final Vector3f pos = new Vector3f();
    private Consumer<Vector3f> function;

    public SDFCoordModify setFunction(Consumer<Vector3f> function) {
        this.function = function;
        return this;
    }

    @Override
    public float getDistance(float x, float y, float z) {
        pos.set(x, y, z);
        function.accept(pos);
        return this.source.getDistance(pos.x(), pos.y(), pos.z());
    }
}
