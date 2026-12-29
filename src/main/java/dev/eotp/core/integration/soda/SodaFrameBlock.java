package dev.eotp.core.integration.soda;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** React to an actual ignition after vanilla checks and item consumption. No global interaction hook. */
final class SodaFrameBlock extends Block {
    private static final MapCodec<SodaFrameBlock> CODEC = simpleCodec(SodaFrameBlock::new);
    SodaFrameBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<SodaFrameBlock> codec() { return CODEC; }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block changed, BlockPos source, boolean piston) {
        super.neighborChanged(state,level,pos,changed,source,piston);
        if (level instanceof ServerLevel server && source.equals(pos.above())
                && server.getBlockState(source).getBlock() instanceof BaseFireBlock)
            // Wait until the ignition's neighbour-shape pass is over, or its old fire state
            // can invalidate the new portal in the same block update.
            server.scheduleTick(pos,this,1);
    }
    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        SodaGate.ignite(level,pos.above());
    }
}
