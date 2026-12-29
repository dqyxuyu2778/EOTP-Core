package dev.eotp.core.dimension.eden.blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.grower.TreeGrower;
public final class AquatusSapling extends SaplingBlock {
    public AquatusSapling(TreeGrower grower) {super(grower, Properties.ofFullCopy(Blocks.OAK_SAPLING));}
	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter world, BlockPos pos) {
		return state.is(Blocks.SAND) || state.is(Blocks.GRAVEL) || state.is(Blocks.SUSPICIOUS_SAND) || state.is(Blocks.SUSPICIOUS_GRAVEL) || super.mayPlaceOn(state, world, pos);
	}
}
