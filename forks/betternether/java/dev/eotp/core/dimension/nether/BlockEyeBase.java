package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;


import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.util.RandomSource;

public class BlockEyeBase extends Block {
    public BlockEyeBase(Properties settings) {
        super(settings);
    }

    public boolean allowsSpawning(BlockState state, BlockGetter view, BlockPos pos, EntityType<?> type) {
        return false;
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
        BlockPos blockPos = pos.above();
        Block up = world.getBlockState(blockPos).getBlock();
        BlockState upState = world.getBlockState(blockPos);
        if (up != NetherBlocksHelper.block("betternether:betternether/eye_vine") && !upState.is(BlockTags.LEAVES) && up != Blocks.NETHERRACK)
            return Blocks.AIR.defaultBlockState();
        else
            return state;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader world, BlockPos pos, BlockState state) {
        return new ItemStack(NetherBlocksHelper.block("betternether:betternether/eye_seed"));
    }
}
