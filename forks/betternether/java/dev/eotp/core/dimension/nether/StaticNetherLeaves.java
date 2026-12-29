package dev.eotp.core.dimension.nether;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

public class StaticNetherLeaves extends LeavesBlock {
    public StaticNetherLeaves(Properties properties) { super(properties); }
    @Override public boolean isRandomlyTicking(BlockState state) { return false; }
    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {}
    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {}
}
