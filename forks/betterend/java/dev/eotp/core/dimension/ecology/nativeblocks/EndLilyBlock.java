package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.google.common.collect.Lists;

import java.util.Collections;
import java.util.List;

public class EndLilyBlock extends UnderwaterPlantBlock {
    public static final net.minecraft.world.level.block.state.properties.Property<String> SHAPE = BlocksHelper.SHAPE;
    private static final VoxelShape SHAPE_BOTTOM = Block.box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape SHAPE_TOP = Block.box(2, 0, 2, 14, 6, 14);

    public EndLilyBlock() {
        super(Properties.ofFullCopy(Blocks.SEAGRASS).offsetType(OffsetType.NONE)
                .lightLevel((state) -> state.getValue(SHAPE).equals("top") ? 13 : 0)
        );
    }

    @Override
    public BlockState updateShape(
            BlockState state,
            Direction facing,
            BlockState neighborState,
            LevelAccessor world,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        if (!canSurvive(state, world, pos)) {
            return state.getValue(SHAPE).equals("top")
                    ? Blocks.AIR.defaultBlockState()
                    : Blocks.WATER.defaultBlockState();
        } else {
            return state;
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        Vec3 vec3d = state.getOffset(view, pos);
        VoxelShape shape = state.getValue(SHAPE).equals("top") ? SHAPE_TOP : SHAPE_BOTTOM;
        return shape.move(vec3d.x, vec3d.y, vec3d.z);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(SHAPE);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(SHAPE).equals("top") ? Fluids.EMPTY.defaultFluidState() : Fluids.WATER.getSource(
                false);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        if (state.getValue(SHAPE).equals("top")) {
            return world.getBlockState(pos.below()).getBlock() == this;
        } else if (state.getValue(SHAPE).equals("bottom")) {
            return isTerrain(world.getBlockState(pos.below()));
        } else {
            BlockState up = world.getBlockState(pos.above());
            BlockState down = world.getBlockState(pos.below());
            return up.getBlock() == this && down.getBlock() == this;
        }
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (state.getValue(SHAPE).equals("top")) {
            return Lists.newArrayList(
                    new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/basic/end_lily_leaf")), builder.getLevel().random.nextIntBetweenInclusive(1, 2)),
                    new ItemStack(NetherBlocksHelper.block("betterend:betterend/end_lily_seed"), builder.getLevel().random.nextIntBetweenInclusive(1, 2))
            );
        }
        return Collections.emptyList();
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader levelReader, BlockPos blockPos, BlockState blockState) {
        return new ItemStack(NetherBlocksHelper.block("betterend:betterend/end_lily_seed"));
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader world, BlockPos pos, BlockState state) {
        return false;
    }

    @Override
    public boolean isBonemealSuccess(Level world, RandomSource random, BlockPos pos, BlockState state) {
        return false;
    }

    @Override
    public boolean isTerrain(BlockState state) {
        return state.is(BlocksHelper.END_STONES);
    }
}
