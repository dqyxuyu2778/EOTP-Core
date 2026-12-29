package dev.eotp.core.fusion;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Six faces, nine independent beams per face. Neither probing nor an active beam loads a chunk. */
final class FusionGrid {
    private FusionGrid() {}
    static final int MIN = 3, MAX = 16;
    static BlockPos position(BlockPos core, Direction axis, int a, int b, int distance) {
        BlockPos center = core.relative(axis, distance);
        return switch (axis.getAxis()) {
            case X -> center.offset(0, a, b);
            case Y -> center.offset(a, 0, b);
            case Z -> center.offset(a, b, 0);
        };
    }
    static boolean aligned(BlockPos core, BlockPos port, Direction front) {
        int x = core.getX()-port.getX(), y = core.getY()-port.getY(), z = core.getZ()-port.getZ();
        int d = x * front.getStepX() + y * front.getStepY() + z * front.getStepZ();
        return d >= MIN && d <= MAX && Math.abs(x-front.getStepX()*d) <= 1
                && Math.abs(y-front.getStepY()*d) <= 1 && Math.abs(z-front.getStepZ()*d) <= 1;
    }
    static List<FusionInjector> occupied(Level level, BlockPos core) {
        var result = new ArrayList<FusionInjector>();
        var cursor = new BlockPos.MutableBlockPos();
        for (var face : Direction.values()) {
            for (int i=-1; i<=1; ++i) for (int j=-1; j<=1; ++j) {
                cursor.set(position(core,face,i,j,0));
                for (int dist=1; dist<=MAX; ++dist) {
                    cursor.move(face);
                    if (!level.hasChunkAt(cursor)) break;
                    var state = level.getBlockState(cursor);
                    if (state.isAir()) continue;
                    if (state.getBlock() instanceof FusionMachines.Emitter) {
                        if (level.getBlockEntity(cursor) instanceof FusionInjector port && !port.isRemoved()
                                && aligned(core, cursor, port.front()) && !port.contents().isEmpty()) {
                            result.add(port);
                        }
                        break;
                    }
                    if (!state.getCollisionShape(level,cursor).isEmpty()) break;
                }
            }
        }
        return List.copyOf(result);
    }
}
