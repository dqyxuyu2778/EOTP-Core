package dev.eotp.core.dimension.eden.blocks;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

@SuppressWarnings("all")

public class BalloonMushroomSmallBlock extends net.minecraft.world.level.block.SaplingBlock {
	private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 8, 12);
	
	public BalloonMushroomSmallBlock() {
		super(new net.minecraft.world.level.block.grower.TreeGrower("edenring:edenring/balloon_mushroom",
            java.util.Optional.empty(), java.util.Optional.of(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE,
                dev.eotp.core.dimension.eden.EdenDevices.id("balloon_mushroom_tree"))), java.util.Optional.empty()),
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_SAPLING).offsetType(OffsetType.XZ));
	}
	
	@Override
	public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
		Vec3 vec3d = state.getOffset(view, pos);
		return SHAPE.move(vec3d.x, vec3d.y, vec3d.z);
	}
	
	@Override
	protected boolean mayPlaceOn(BlockState blockState, BlockGetter blockGetter, BlockPos blockPos) {
		return blockState.is(dev.eotp.core.dimension.eden.EdenFlora.EDEN_MYCELIUM.get());
	}
	
	@Override
	public void advanceTree(ServerLevel level, BlockPos pos, BlockState blockState, RandomSource random) {
		BlockPos start = getStart(level, pos);
		if (start == null) {
			super.advanceTree(level, pos, blockState, random);
			return;
		};
		level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE).getOptional(dev.eotp.core.dimension.eden.EdenDevices.id("old_balloon_mushroom_tree")).ifPresent(feature -> feature.place(level,level.getChunkSource().getGenerator(),random,start));
	}
	
	private BlockPos getStart(ServerLevel level, BlockPos pos) {
		MutableBlockPos p = pos.mutable();
		if (hasSquare(level, p)) return p;
		if (hasSquare(level, p.setX(pos.getX() - 1))) return p;
		if (hasSquare(level, p.setZ(pos.getZ() - 1))) return p;
		if (hasSquare(level, p.setX(pos.getX()))) return p;
		return null;
	}
	
	private boolean hasSquare(ServerLevel level, BlockPos pos) {
		MutableBlockPos p = pos.mutable();
		if (!level.getBlockState(p).is(this)) return false;
		if (!level.getBlockState(p.setX(pos.getX() + 1)).is(this)) return false;
		if (!level.getBlockState(p.setZ(pos.getZ() + 1)).is(this)) return false;
		if (!level.getBlockState(p.setX(pos.getX())).is(this)) return false;
		return true;
	}
}
