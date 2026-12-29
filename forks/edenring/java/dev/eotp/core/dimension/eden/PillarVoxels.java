package dev.eotp.core.dimension.eden;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import com.google.common.collect.*;
import java.util.*;
import java.util.function.*;
final class PillarVoxels {
    private final SDF shape;
    private final List<Function<PillarBlockInfo,BlockState>> postProcesses = new ArrayList<>();
    private Predicate<BlockState> canReplace;
    PillarVoxels(SDF shape) { this.shape = shape; }
    void decorate(Function<PillarBlockInfo,BlockState> brush) { postProcesses.add(brush); }
    PillarVoxels replace(Predicate<BlockState> rule) { canReplace = rule; return this; }
public void fillRecursive(ServerLevelAccessor world, BlockPos start) {
        Map<BlockPos, PillarBlockInfo> mapWorld = Maps.newHashMap();
        Map<BlockPos, PillarBlockInfo> addInfo = Maps.newHashMap();
        Set<BlockPos> blocks = Sets.newHashSet();
        Set<BlockPos> ends = Sets.newHashSet();
        Set<BlockPos> add = Sets.newHashSet();
        ends.add(new BlockPos(0, 0, 0));
        boolean run = true;

        MutableBlockPos bPos = new MutableBlockPos();

        while (run) {
            for (BlockPos center : ends) {
                for (Direction dir : Direction.values()) {
                    bPos.set(center).move(dir);
                    BlockPos wpos = bPos.offset(start);

                    if (!blocks.contains(bPos) && canReplace.test(world.getBlockState(wpos))) {
                        if (shape.getDistance(bPos.getX(), bPos.getY(), bPos.getZ()) < 0) {
                            BlockState state = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
                            PillarBlockInfo.create(mapWorld, addInfo, wpos).setState(state);
                            add.add(bPos.immutable());
                        }
                    }
                }
            }

            blocks.addAll(ends);
            ends.clear();
            ends.addAll(add);
            add.clear();

            run &= !ends.isEmpty();
        }

        List<PillarBlockInfo> infos = new ArrayList<PillarBlockInfo>(mapWorld.values());
        if (infos.size() > 0) {
            Collections.sort(infos);
            postProcesses.forEach((postProcess) -> {
                infos.forEach((info) -> {
                    info.setState(postProcess.apply(info));
                });
            });
            infos.forEach((info) -> {
                world.setBlock(info.getPos(), info.getState(), 2);
            });

            infos.clear();
            infos.addAll(addInfo.values());
            Collections.sort(infos);
            postProcesses.forEach((postProcess) -> {
                infos.forEach((info) -> {
                    info.setState(postProcess.apply(info));
                });
            });
            infos.forEach((info) -> {
                if (canReplace.test(world.getBlockState(info.getPos()))) {
                    world.setBlock(info.getPos(), info.getState(), 2);
                }
            });
        }
    }
}
