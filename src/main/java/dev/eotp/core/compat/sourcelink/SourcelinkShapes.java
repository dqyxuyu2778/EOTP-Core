package dev.eotp.core.compat.sourcelink;

import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import static net.minecraft.world.level.block.Block.box;

/**
 * Solid parts of the EOTP block models, in model pixels. The unmodified
 * BlockBehaviour collision path reads the outline and caches it per state.
 * No client asset access, rendering state or neighbouring blocks are needed.
 */
public final class SourcelinkShapes {
    private SourcelinkShapes() {}

    public static final VoxelShape RADIATION = union(
        box(6, 0, 6, 10, 3, 10),
        box(4, 3, 4, 12, 5, 12),
        box(4, 5, 4, 12, 6, 12),
        box(5, 6, 5, 11, 7, 11),
        box(4, 7, 4, 12, 13, 12),
        box(5, 13, 5, 11, 14, 11),
        box(6, 14, 6, 10, 15, 10),
        box(7, 15, 7, 9, 16, 9),
        box(7, 0, 2, 9, 2, 6),
        box(7, 2, 1, 9, 4, 4),
        box(7, 2, 4, 9, 3, 6),
        box(7, 4, 1, 9, 6, 4),
        box(7, 6, 1, 9, 9, 3),
        box(7, 9, 0, 9, 13, 4),
        box(7, 13, 1, 9, 14, 4),
        box(7, 14, 2, 9, 15, 4),
        box(10, 0, 7, 14, 2, 9),
        box(12, 2, 7, 15, 4, 9),
        box(10, 2, 7, 12, 3, 9),
        box(12, 4, 7, 15, 6, 9),
        box(13, 6, 7, 15, 9, 9),
        box(12, 9, 7, 16, 13, 9),
        box(12, 13, 7, 15, 14, 9),
        box(12, 14, 7, 14, 15, 9),
        box(7, 0, 10, 9, 2, 14),
        box(7, 2, 12, 9, 4, 15),
        box(7, 2, 10, 9, 3, 12),
        box(7, 4, 12, 9, 6, 15),
        box(7, 6, 13, 9, 9, 15),
        box(7, 9, 12, 9, 13, 16),
        box(7, 13, 12, 9, 14, 15),
        box(7, 14, 12, 9, 15, 14),
        box(2, 0, 7, 6, 2, 9),
        box(1, 2, 7, 4, 4, 9),
        box(4, 2, 7, 6, 3, 9),
        box(1, 4, 7, 4, 6, 9),
        box(1, 6, 7, 3, 9, 9),
        box(0, 9, 7, 4, 13, 9),
        box(1, 13, 7, 4, 14, 9),
        box(2, 14, 7, 4, 15, 9));

    // A solid ruby target and four scrollwork feet. The space below the bowl is open.
    public static final VoxelShape CELEBRATION = union(
        box(4, 3, 4, 12, 5, 12),
        box(4, 5, 4, 12, 6, 12),
        box(4.5, 6, 4.5, 11.5, 13, 11.5),
        box(5, 13, 5, 11, 14, 11),
        box(6, 14, 6, 10, 15, 10),
        box(7, 15, 7, 9, 16, 9),
        box(2, 0, 2, 5, 2, 5),
        box(11, 0, 2, 14, 2, 5),
        box(11, 0, 11, 14, 2, 14),
        box(2, 0, 11, 5, 2, 14),
        box(2, 2, 2, 5, 3, 5),
        box(11, 2, 2, 14, 3, 5),
        box(11, 2, 11, 14, 3, 14),
        box(2, 2, 11, 5, 3, 14),
        box(2, 3, 2, 4, 5, 5),
        box(11, 3, 2, 14, 5, 4),
        box(12, 3, 11, 14, 5, 14),
        box(2, 3, 12, 5, 5, 14),
        box(4, 3, 2, 7, 5, 4),
        box(12, 3, 4, 14, 5, 7),
        box(9, 3, 12, 12, 5, 14),
        box(2, 3, 9, 4, 5, 12),
        box(2, 5, 2, 4, 10, 4),
        box(12, 5, 2, 14, 10, 4),
        box(12, 5, 12, 14, 10, 14),
        box(2, 5, 12, 4, 10, 14),
        box(1, 10, 2, 5, 13, 4),
        box(12, 10, 1, 14, 13, 5),
        box(11, 10, 12, 15, 13, 14),
        box(2, 10, 11, 4, 13, 15),
        box(2, 13, 2, 4, 14, 4),
        box(12, 13, 2, 14, 14, 4),
        box(12, 13, 12, 14, 14, 14),
        box(2, 13, 12, 4, 14, 14));

    // The two transparent curtains above the arms are light.
    public static final VoxelShape AURORIAN = union(
        box(6, 0, 6, 10, 6.08, 10),
        box(7, 5.32, 0, 9, 10.64, 6),
        box(7, 0, 4, 9, 5.32, 6),
        box(7, 0, 1, 9, 2.28, 4),
        box(0, 5.32, 7, 6, 10.64, 9),
        box(4, 0, 7, 6, 5.32, 9),
        box(1, 0, 7, 4, 2.28, 9),
        box(7, 5.32, 10, 9, 10.64, 16),
        box(7, 0, 10, 9, 5.32, 12),
        box(7, 0, 12, 9, 2.28, 15),
        box(10, 5.32, 7, 16, 10.64, 9),
        box(10, 0, 7, 12, 5.32, 9),
        box(12, 0, 7, 15, 2.28, 9));

    // Glass and copper are solid. The condensate and suspended drop are not.
    public static final VoxelShape DISTILLATION = union(
        basin(3, 6, 6),
        box(3, 5.8, 4, 13, 6.6, 12),
        box(3.5, 6.6, 4.5, 9.5, 7.4, 11.5),
        box(3.85, 7.4, 4.85, 9.15, 10.8, 11.15),
        box(4.5, 10.8, 5.6, 8.5, 11.8, 10.4),
        box(5, 11.8, 6.3, 8, 12.6, 9.7),
        box(5.7, 12.6, 7, 7.3, 15.1, 9),
        box(5.7, 14.7, 7, 11.7, 15.95, 9),
        box(10.45, 11.95, 7, 11.7, 15.1, 9),
        box(10.05, 12.2, 6.6, 12.1, 13.15, 9.4),
        box(10.65, 11.45, 7.4, 11.5, 12.05, 8.6),
        box(9.7, 6.6, 6.55, 12.4, 7.15, 9.65),
        box(9.35, 7.15, 6.1, 12.8, 8.45, 10.1),
        box(9.1, 8.45, 5.9, 13, 8.92, 10.3));

    // Hanging flask, then the five support pieces repeated on all four sides.
    public static final VoxelShape FERMENTATION = union(
        box(6, 12, 6, 10, 16, 10),
        box(7, 10, 7, 9, 12, 9),
        box(5, 9, 5, 11, 10, 11),
        box(4, 5, 4, 12, 9, 12),
        box(5, 4, 5, 11, 5, 11),
        box(7, 11, 1, 9, 15, 6),
        box(10, 11, 7, 15, 15, 9),
        box(7, 11, 10, 9, 15, 15),
        box(1, 11, 7, 6, 15, 9),
        box(7, 9, 1, 9, 11, 3),
        box(13, 9, 7, 15, 11, 9),
        box(7, 9, 13, 9, 11, 15),
        box(1, 9, 7, 3, 11, 9),
        box(7, 5, 3, 9, 8, 4),
        box(12, 5, 7, 13, 8, 9),
        box(7, 5, 12, 9, 8, 13),
        box(3, 5, 7, 4, 8, 9),
        box(7, 3, 3, 9, 5, 5),
        box(11, 3, 7, 13, 5, 9),
        box(7, 3, 11, 9, 5, 13),
        box(3, 3, 7, 5, 5, 9),
        box(7, 0, 1, 9, 3, 5),
        box(11, 0, 7, 15, 3, 9),
        box(7, 0, 11, 9, 3, 15),
        box(1, 0, 7, 5, 3, 9));

    // The two handle openings stay clear. The hovering pearl is a rendered effect.
    public static final VoxelShape BUBBLE = union(
        basin(3, 9, 9),
        box(3.4, 8.82, 3.4, 12.6, 9.26, 12.6),
        box(4.13, 9.22, 4.13, 11.87, 9.66, 11.87),
        box(4.48, 9.6, 4.48, 11.52, 13.24, 11.52),
        box(4.27, 13.15, 4.27, 11.73, 13.62, 11.73),
        box(5.2, 13.55, 5.2, 10.8, 14.28, 10.8),
        box(6.25, 14.19, 6.25, 9.75, 14.62, 9.75),
        box(6.9, 14.58, 6.9, 9.1, 15.16, 9.1),
        box(7.34, 15.09, 7.34, 8.66, 15.68, 8.66),
        box(11.15, 8.7, 6.65, 14.15, 9.75, 9.35),
        box(12.35, 9.68, 7.08, 14, 12.94, 8.92),
        box(13.84, 10.44, 7.31, 14.1, 12.24, 8.69),
        box(11.11, 12.56, 7, 14.1, 13.82, 9),
        box(11.12, 13.08, 7.11, 12.56, 14.68, 8.89),
        box(11.29, 14.57, 7.41, 12.38, 15.32, 8.59),
        box(1.85, 8.7, 6.65, 4.85, 9.75, 9.35),
        box(2, 9.68, 7.08, 3.65, 12.94, 8.92),
        box(1.9, 10.44, 7.31, 2.16, 12.24, 8.69),
        box(1.9, 12.56, 7, 4.89, 13.82, 9),
        box(3.44, 13.08, 7.11, 4.88, 14.68, 8.89),
        box(3.62, 14.57, 7.41, 4.71, 15.32, 8.59),
        box(6.89, 6.42, 1.73, 9.11, 9.74, 3.55),
        box(7.33, 7.5, 1.63, 8.67, 9.2, 1.82),
        box(7.52, 8.32, 1.49, 8.48, 9.15, 1.83),
        box(7.24, 9.27, 2.13, 8.76, 10.47, 4.84),
        box(6.89, 6.42, 12.45, 9.11, 9.74, 14.27),
        box(7.33, 7.5, 14.18, 8.67, 9.2, 14.37),
        box(7.52, 8.32, 14.17, 8.48, 9.15, 14.51),
        box(7.24, 9.27, 11.16, 8.76, 10.47, 13.87));

    public static final VoxelShape DRAGON_BREATH = union(
        box(2, 0, 2, 14, 1, 14),
        box(3, 1, 3, 13, 2, 13),
        box(4, 2, 4, 12, 6, 12),
        box(5, 6, 5, 11, 9, 11),
        box(4, 6, 4, 12, 7, 12),
        box(4, 9, 4, 12, 10, 12),
        box(6, 2, 3, 10, 6, 4),
        box(7, 0, 2, 9, 3, 4),
        box(3, 2, 6, 4, 6, 10),
        box(2, 0, 7, 4, 3, 9),
        box(6, 2, 12, 10, 6, 13),
        box(7, 0, 12, 9, 3, 14),
        box(12, 2, 6, 13, 6, 10),
        box(12, 0, 7, 14, 3, 9),
        box(2, 7, 6, 5, 12, 11),
        box(1, 6, 6, 3, 9, 12),
        box(1, 9, 9, 3, 11, 13),
        box(2, 12, 9, 4, 14, 12),
        box(2, 14, 11, 3, 15, 13),
        box(2, 8, 4, 5, 10, 6),
        box(3, 10, 5, 4, 11, 6),
        box(3, 7, 4, 4, 8, 5),
        box(1, 7, 11, 2, 8, 14),
        box(11, 7, 6, 14, 12, 11),
        box(13, 6, 6, 15, 9, 12),
        box(13, 9, 9, 15, 11, 13),
        box(11, 12, 9, 13, 14, 12),
        box(11, 14, 11, 12, 15, 13),
        box(11, 8, 4, 14, 10, 6),
        box(12, 10, 5, 13, 11, 6),
        box(12, 7, 4, 13, 8, 5),
        box(13, 7, 11, 14, 8, 14),
        box(6, 11, 6, 10, 15, 10),
        box(7, 15, 7, 9, 16, 9),
        box(7, 10, 7, 9, 11, 9));

    public static final VoxelShape AMBROSIUM = union(
        basin(4, 7, 9),
        box(7, 8, 2, 9, 11.75, 6),
        box(7, 11.75, 2, 9, 13.1, 3.45),
        box(2, 8, 7, 6, 11.75, 9),
        box(2, 11.75, 7, 3.45, 13.1, 9),
        box(7, 8, 10, 9, 11.75, 14),
        box(7, 11.75, 12.55, 9, 13.1, 14),
        box(10, 8, 7, 14, 11.75, 9),
        box(12.55, 11.75, 7, 14, 13.1, 9),
        box(6, 7, 6, 10, 8.5, 10),
        box(5.75, 8.25, 5.75, 10.25, 9, 10.25),
        crystal(8, 9.5, 8, -22.5,
            new Tier(10.598, 0.65), new Tier(13.709, 1.3),
            new Tier(14.929, 0.91), new Tier(15.6, 0.416)),
        crystal(7.45, 9.65, 7.9, 22.5,
            new Tier(10.316, 0.3875), new Tier(12.203, 0.775),
            new Tier(12.943, 0.5425), new Tier(13.35, 0.248)));

    private static VoxelShape basin(double inset, double top, double post) {
        return union(
            box(inset, 3, inset, 16 - inset, top, 16 - inset),
            box(7, 0, 2, 9, 3, 5), box(7, 3, 2, 9, post, 3),
            box(2, 0, 7, 5, 3, 9), box(2, 3, 7, 3, post, 9),
            box(7, 0, 11, 9, 3, 14), box(7, 3, 13, 9, post, 14),
            box(11, 0, 7, 14, 3, 9), box(13, 3, 7, 14, post, 9));
    }

    private static VoxelShape union(VoxelShape... parts) {
        VoxelShape result = Shapes.empty();
        for (VoxelShape part : parts) {
            result = Shapes.joinUnoptimized(result, part, BooleanOp.OR);
        }
        return result.optimize();
    }

    // All tiers of one leaning crystal must share the same scan lines. Slicing
    // the individual tiers on separate grids would leave holes at the seams.
    private record Tier(double top, double radius) {}

    private static VoxelShape crystal(double x, double y, double z, double degrees, Tier... tiers) {
        double sin = Math.sin(Math.toRadians(degrees));
        double cos = Math.cos(Math.toRadians(degrees));
        double minY = y - Math.abs(sin) * tiers[0].radius();
        Tier tip = tiers[tiers.length - 1];
        double maxY = y + cos * (tip.top() - y) + Math.abs(sin) * tip.radius();
        VoxelShape result = Shapes.empty();
        // Anchor a quarter-pixel grid at the root to keep both crystal axes solid.
        for (int row = (int) Math.floor(4 * (minY - y)); row < 4 * (maxY - y); row++) {
            double from = Math.max(minY, y + row * 0.25);
            double to = Math.min(maxY, y + (row + 1) * 0.25);
            double dy = (from + to) / 2 - y;
            double bottom = y;
            for (Tier tier : tiers) {
                // Inverse rotation gives the row's allowed X interval on each local axis.
                double low = (cos * dy - (bottom - y)) / sin;
                double high = (cos * dy - (tier.top() - y)) / sin;
                double left = Math.max((-tier.radius() - sin * dy) / cos, Math.min(low, high));
                double right = Math.min((tier.radius() - sin * dy) / cos, Math.max(low, high));
                if (right > left) {
                    VoxelShape slab = box(x + left, from, z - tier.radius(), x + right, to, z + tier.radius());
                    result = Shapes.joinUnoptimized(result, slab, BooleanOp.OR);
                }
                bottom = tier.top();
            }
        }
        return result;
    }
}
