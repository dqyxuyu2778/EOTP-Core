package dev.eotp.core.dimension.nether;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class BlockObsidianGlass extends Block {
    public BlockObsidianGlass() {
        super(BlockBehaviour.Properties.ofFullCopy(Blocks.OBSIDIAN)
                                 .noOcclusion()
                                 .isSuffocating((arg1, arg2, arg3) -> {
                                     return false;
                                 })
                                 .isViewBlocking((arg1, arg2, arg3) -> {
                                     return false;
                                 }));
    }

    @OnlyIn(Dist.CLIENT)
    public float getShadeBrightness(BlockState state, BlockGetter view, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter view, BlockPos pos) {
        return true;
    }

    @OnlyIn(Dist.CLIENT)
    public boolean skipRendering(BlockState state, BlockState neighbor, Direction facing) {
        return neighbor.getBlock() == this || super.skipRendering(state, neighbor, facing);
    }
}
