package dev.eotp.core.dimension.eden;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

public class PillarBlockInfo implements Comparable<PillarBlockInfo> {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private final Map<BlockPos, PillarBlockInfo> blocks;
    private final Map<BlockPos, PillarBlockInfo> add;
    private final BlockPos pos;
    private BlockState state;

    public static PillarBlockInfo create(Map<BlockPos, PillarBlockInfo> blocks, Map<BlockPos, PillarBlockInfo> add, BlockPos pos) {
        return new PillarBlockInfo(blocks, add, pos);
    }

    private PillarBlockInfo(Map<BlockPos, PillarBlockInfo> blocks, Map<BlockPos, PillarBlockInfo> add, BlockPos pos) {
        this.blocks = blocks;
        this.add = add;
        this.pos = pos;
        blocks.put(pos, this);
    }

    public BlockState getState() {
        return state;
    }

    public BlockState getState(BlockPos pos) {
        PillarBlockInfo info = blocks.get(pos);
        if (info == null) {
            info = add.get(pos);
            return info == null ? AIR : info.getState();
        }
        return info.getState();
    }

    public void setState(BlockState state) {
        this.state = state;
    }

    public void setState(BlockPos pos, BlockState state) {
        PillarBlockInfo info = blocks.get(pos);
        if (info != null) {
            info.setState(state);
        }
    }

    public BlockState getState(Direction dir) {
        PillarBlockInfo info = blocks.get(pos.relative(dir));
        if (info == null) {
            info = add.get(pos.relative(dir));
            return info == null ? AIR : info.getState();
        }
        return info.getState();
    }

    public BlockState getState(Direction dir, int distance) {
        PillarBlockInfo info = blocks.get(pos.relative(dir, distance));
        if (info == null) {
            return AIR;
        }
        return info.getState();
    }

    public BlockState getStateUp() {
        return getState(Direction.UP);
    }

    public BlockState getStateDown() {
        return getState(Direction.DOWN);
    }

    @Override
    public int hashCode() {
        return pos.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof PillarBlockInfo)) {
            return false;
        }
        return pos.equals(((PillarBlockInfo) obj).pos);
    }

    @Override
    public int compareTo(PillarBlockInfo info) {
        return this.pos.getY() - info.pos.getY();
    }

    public BlockPos getPos() {
        return pos;
    }

    public void setBlockPos(BlockPos pos, BlockState state) {
        PillarBlockInfo info = new PillarBlockInfo(blocks, add, pos);
        info.state = state;
        add.put(pos, info);
    }
}
