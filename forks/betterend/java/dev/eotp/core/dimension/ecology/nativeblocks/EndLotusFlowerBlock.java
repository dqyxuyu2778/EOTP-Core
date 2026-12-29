package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import com.google.common.collect.Lists;

import java.util.List;

public class EndLotusFlowerBlock extends BasePlantBlock {
    private static final VoxelShape SHAPE_OUTLINE = Block.box(2, 0, 2, 14, 14, 14);
    private static final VoxelShape SHAPE_COLLISION = Block.box(0, 0, 0, 16, 2, 16);

    public EndLotusFlowerBlock() {
        super(Properties.ofFullCopy(Blocks.FERN).offsetType(OffsetType.NONE).mapColor(MapColor.COLOR_PINK).lightLevel((bs) -> 15));
    }

    @Override
    public boolean isTerrain(BlockState state) {
        return state.is(NetherBlocksHelper.block("betterend:betterend/end_lotus_stem"));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return SHAPE_OUTLINE;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return SHAPE_COLLISION;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        int count = builder.getLevel().random.nextIntBetweenInclusive(1, 2);
        return Lists.newArrayList(new ItemStack(NetherBlocksHelper.block("betterend:betterend/end_lotus_seed"), count));
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ItemStack getCloneItemStack(LevelReader levelReader, BlockPos blockPos, BlockState blockState) {
        return new ItemStack(NetherBlocksHelper.block("betterend:betterend/end_lotus_seed"));
    }
}
