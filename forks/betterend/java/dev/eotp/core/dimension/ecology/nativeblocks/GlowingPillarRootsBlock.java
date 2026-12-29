package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class GlowingPillarRootsBlock extends UpDownPlantBlock {
    public static final net.minecraft.world.level.block.state.properties.Property<String> SHAPE = BlocksHelper.SHAPE;

    public GlowingPillarRootsBlock() {
        super(Properties.ofFullCopy(Blocks.MUSHROOM_STEM).offsetType(OffsetType.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(SHAPE);
    }

    @Override
    protected boolean isTerrain(BlockState state) {
        return state.is(NetherBlocksHelper.block("betterend:betterend/basic/amber_moss"));
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ItemStack getCloneItemStack(LevelReader levelReader, BlockPos blockPos, BlockState blockState) {
        return new ItemStack(NetherBlocksHelper.block("betterend:betterend/glowing_pillar_seed"));
    }
}
