package dev.eotp.core.dimension.eden.blocks;


import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import dev.eotp.core.dimension.eden.MHelper;
public class LimphiumSapling extends net.minecraft.world.level.block.BushBlock implements net.minecraft.world.level.block.BonemealableBlock {
    protected com.mojang.serialization.MapCodec<LimphiumSapling> codec() {return simpleCodec(unused -> new LimphiumSapling());}
    public boolean isValidBonemealTarget(net.minecraft.world.level.LevelReader level,BlockPos pos,BlockState state){return level.isEmptyBlock(pos.above());}
	public LimphiumSapling() {
		super(BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK).randomTicks());
	}
	
	@Override
	public boolean isBonemealSuccess(Level world, RandomSource random, BlockPos pos, BlockState state) {
		return random.nextInt(8) == 0;
	}
	
	@Override
	public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
		grow(level, random, pos, state);
	}
	
	public static void grow(WorldGenLevel level, RandomSource random, BlockPos pos, BlockState state) {
		int h = MHelper.randRange(2, 4, random);
		MutableBlockPos p = pos.mutable().setY(pos.getY() + 1);
		for (int i = 1; i < h; i++) {
			if (!level.getBlockState(p).isAir()) {
				h = i;
				break;
			}
			p.setY(p.getY() + 1);
		}
		if (h < 2) return;
		p.set(pos).setY(pos.getY() + 1);
		int max = h - 1;
		BlockState stem = dev.eotp.core.dimension.eden.EdenFlora.LIMPHIUM.get().defaultBlockState().setValue(BlockStateProperties.HALF, Half.BOTTOM);
		BlockState top = dev.eotp.core.dimension.eden.EdenFlora.LIMPHIUM.get().defaultBlockState().setValue(BlockStateProperties.HALF, Half.TOP);
		for (int i = 1; i < max; i++) {
			level.setBlock(p, stem, 2);
			p.setY(p.getY() + 1);
		}
		level.setBlock(p, top, 2);
		level.setBlock(pos, stem, 3);
	}
	
	@Override
	public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
		this.tick(state, world, pos, random);
	}
	
	@Override
	@SuppressWarnings("deprecation")
	public void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
		super.tick(state, world, pos, random);
		if (isBonemealSuccess(world, random, pos, state)) {
			performBonemeal(world, random, pos, state);
		}
	}
}
