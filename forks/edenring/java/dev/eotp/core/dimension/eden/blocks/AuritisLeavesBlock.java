package dev.eotp.core.dimension.eden.blocks;


import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
public class AuritisLeavesBlock extends net.minecraft.world.level.block.LeavesBlock {
	
	public AuritisLeavesBlock() {
		super(BlockBehaviour.Properties.ofFullCopy(Blocks.AZALEA_LEAVES).mapColor(MapColor.GOLD));
	}

	@Override
	public void animateTick(BlockState blockState, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(128) == 0 && level.getBlockState(pos.below()).isAir()) {
			float dx = random.nextFloat();
			float dz = random.nextFloat();
			level.addParticle(dev.eotp.core.dimension.eden.EdenDevices.AURITIS_LEAF_PARTICLE.get(), pos.getX() + dx, pos.getY() - 0.01F, pos.getZ() + dz, 0, 0, 0);
		}
	}
}
