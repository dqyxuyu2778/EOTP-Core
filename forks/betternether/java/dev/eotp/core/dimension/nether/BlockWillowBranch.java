package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.nether.NetherPlantShapes.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.google.common.collect.Lists;

import java.util.List;
import net.minecraft.world.level.LevelAccessor;

public class BlockWillowBranch extends Block {
    private static final VoxelShape V_SHAPE = Block.box(4, 0, 4, 12, 16, 12);
    public static final EnumProperty<WillowBranchShape> SHAPE = EnumProperty.create("shape", WillowBranchShape.class);

    public BlockWillowBranch() {
        super(Properties.ofFullCopy(Blocks.WARPED_STEM).mapColor(MapColor.TERRACOTTA_RED)
                       .noOcclusion()
                .noOcclusion()
                       .lightLevel(BlockWillowBranch::getLuminance));
        this.registerDefaultState(getStateDefinition().any().setValue(SHAPE, WillowBranchShape.MIDDLE));
    }

    protected static int getLuminance(BlockState state) {
        return state.getOptionalValue(SHAPE).map(s -> s == WillowBranchShape.END ? 15 : 0).orElse(0);
    }

    public float getShadeBrightness(BlockState state, BlockGetter view, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(SHAPE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return V_SHAPE;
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
        if (world.isEmptyBlock(pos.above()) && !world.getBlockState(pos.above()).is(BlockTags.LEAVES))
            return Blocks.AIR.defaultBlockState();
        else
            return state;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader world, BlockPos pos, BlockState state) {
        return new ItemStack(state.getValue(SHAPE) == WillowBranchShape.END
                ? NetherBlocksHelper.block("betternether:betternether/willow_torch")
                : NetherBlocksHelper.block("betternether:betternether/willow_leaves"));
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (state.getValue(SHAPE) == WillowBranchShape.END) {
            return Lists.newArrayList(new ItemStack(NetherBlocksHelper.block("betternether:betternether/willow_torch")));
        } else {
            return Lists.newArrayList();
        }
    }
}
