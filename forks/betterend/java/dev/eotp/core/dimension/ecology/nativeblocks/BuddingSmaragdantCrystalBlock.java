package dev.eotp.core.dimension.ecology.nativeblocks;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;


import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;

import java.util.Collections;
import java.util.List;

public class BuddingSmaragdantCrystalBlock extends RotatedPillarBlock {
    public BuddingSmaragdantCrystalBlock() {
        super(Properties.ofFullCopy(Blocks.GLASS)
                .lightLevel((bs) -> 15)
                .strength(1F)
                .noOcclusion()
                .sound(SoundType.AMETHYST)
                .randomTicks()
                .pushReaction(PushReaction.DESTROY));
    }
    
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return Collections.emptyList();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void randomTick(BlockState blockState, ServerLevel world, BlockPos pos, RandomSource random) {
        Direction dir = Direction.getRandom(random);
        BlockPos side = pos.relative(dir);
        BlockState sideState = world.getBlockState(side);
        if (random.nextInt(20) == 0) {
            if (canShardGrowAtState(sideState)) {
                BlockState shard = NetherBlocksHelper.block("betterend:betterend/smaragdant_crystal_shard").defaultBlockState()
                                                                     .setValue(
                                                                             SmaragdantCrystalShardBlock.WATERLOGGED,
                                                                             sideState.getFluidState()
                                                                                      .getType() == Fluids.WATER
                                                                     )
                                                                     .setValue(SmaragdantCrystalShardBlock.FACING, dir);
                world.setBlockAndUpdate(side, shard);
            }
        }
    }

    public static boolean canShardGrowAtState(BlockState blockState) {
        return blockState.isAir() || blockState.is(Blocks.WATER) && blockState.getFluidState().getAmount() == 8;
    }
}
