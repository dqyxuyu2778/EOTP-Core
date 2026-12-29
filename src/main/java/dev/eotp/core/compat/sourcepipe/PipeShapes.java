package dev.eotp.core.compat.sourcepipe;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.concurrent.atomic.AtomicReferenceArray;

/** Collision and selection share the same packed effective modes as the baked client mesh. */
final class PipeShapes {
    static final VoxelShape[] ALL = new VoxelShape[64];
    private static final VoxelShape[] PULL = new VoxelShape[6], PUSH = new VoxelShape[6];
    private static final AtomicReferenceArray<VoxelShape> VARIANTS = new AtomicReferenceArray<>(4096);
    static {
        ALL[0] = box(4,4,4,12,12,12);
        VoxelShape[] arm = new VoxelShape[6];
        for (int face = 0; face < 6; face++) {
            arm[face] = section(face, 0, 4, 8);
            var root = section(face, 3, 4, 8);
            PULL[face] = Shapes.or(root, section(face, 2, 3, 6), section(face, 0, 2, 10));
            // The JSON shoulder (0.833328..1) has the same width as the narrow tip.
            PUSH[face] = Shapes.or(root, section(face, 1, 3, 6), section(face, .166672, 1, 4));
        }
        for (int i = 1; i < ALL.length; i++) {
            ALL[i] = Shapes.or(ALL[i & (i - 1)], arm[Integer.numberOfTrailingZeros(i)]);
        }
    }
    private PipeShapes() {}

    static VoxelShape forKey(int key) {
        key &= 4095;
        var cached = VARIANTS.get(key);
        if (cached != null) return cached;
        int normal = 0;
        for (int i = 0; i < 6; i++) if (PipeMode.decode(key >>> (i * 2)) == PipeMode.NORMAL) normal |= 1 << i;
        var result = ALL[normal];
        for (int i = 0; i < 6; i++) {
            var valve = switch (PipeMode.decode(key >>> (i * 2))) {
                case PULL -> PULL[i];
                case PUSH -> PUSH[i];
                default -> null;
            };
            if (valve != null) result = Shapes.joinUnoptimized(result, valve, BooleanOp.OR);
        }
        if (result != ALL[normal]) result = result.optimize();
        VARIANTS.compareAndSet(key, null, result);
        return VARIANTS.get(key);
    }

    // Coordinates are in sixteenths, measured inward from the adjacent block face.
    private static VoxelShape section(int face, double from, double to, double width) {
        double a = 8 - width / 2, b = 8 + width / 2;
        double lo = (face & 1) == 0 ? from : 16 - to;
        double hi = (face & 1) == 0 ? to : 16 - from;
        return switch (face / 2) {
            case 0 -> box(a,lo,a,b,hi,b);
            case 1 -> box(a,a,lo,b,b,hi);
            default -> box(lo,a,a,hi,b,b);
        };
    }
    private static VoxelShape box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return Shapes.box(x0/16, y0/16, z0/16, x1/16, y1/16, z1/16);
    }
    static Direction hitSide(Vec3 relative, Direction fallback) {
        double x = Math.abs(relative.x), y = Math.abs(relative.y), z = Math.abs(relative.z);
        if (Math.max(x, Math.max(y, z)) <= .250001) return fallback;
        if (y >= x && y >= z) return relative.y < 0 ? Direction.DOWN : Direction.UP;
        if (z >= x) return relative.z < 0 ? Direction.NORTH : Direction.SOUTH;
        return relative.x < 0 ? Direction.WEST : Direction.EAST;
    }
}
