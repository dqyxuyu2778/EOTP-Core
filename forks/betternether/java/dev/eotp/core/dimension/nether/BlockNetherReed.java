package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;


import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class BlockNetherReed extends Block {
    public static final BooleanProperty TOP = dev.eotp.core.dimension.ecology.PlantStates.TOP;

    public BlockNetherReed() {
        super(Properties.ofFullCopy(Blocks.SUGAR_CANE)
                .mapColor(MapColor.COLOR_CYAN)
                .randomTicks());
        this.registerDefaultState(getStateDefinition().any().setValue(TOP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(TOP);
    }

    @OnlyIn(Dist.CLIENT)
    public float getShadeBrightness(BlockState state, BlockGetter view, BlockPos pos) {
        return 1.0F;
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
        Block up = world.getBlockState(pos.above()).getBlock();
        BlockState down = world.getBlockState(pos.below());
        if (NetherSeedlings.ground(down)) {
            BlockPos posDown = pos.below();
            boolean lava = world.getFluidState(posDown.north()).is(net.minecraft.tags.FluidTags.LAVA);
            lava = lava || world.getFluidState(posDown.south()).is(net.minecraft.tags.FluidTags.LAVA);
            lava = lava || world.getFluidState(posDown.east()).is(net.minecraft.tags.FluidTags.LAVA);
            lava = lava || world.getFluidState(posDown.west()).is(net.minecraft.tags.FluidTags.LAVA);
            if (lava) {
                return up == this ? this.defaultBlockState().setValue(TOP, false) : this.defaultBlockState();
            }
            return Blocks.AIR.defaultBlockState();
        } else if (down.getBlock() != this)
            return Blocks.AIR.defaultBlockState();
        else if (up != this)
            return this.defaultBlockState();
        else
            return this.defaultBlockState().setValue(TOP, false);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        BlockPos posDown = pos.below();
        BlockState down = world.getBlockState(posDown);
        if (NetherSeedlings.ground(down)) {
            boolean lava = world.getFluidState(posDown.north()).is(net.minecraft.tags.FluidTags.LAVA);
            lava = lava || world.getFluidState(posDown.south()).is(net.minecraft.tags.FluidTags.LAVA);
            lava = lava || world.getFluidState(posDown.east()).is(net.minecraft.tags.FluidTags.LAVA);
            lava = lava || world.getFluidState(posDown.west()).is(net.minecraft.tags.FluidTags.LAVA);
            return lava;
        } else
            return down.getBlock() == this;
    }
    
    @Override
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, world, pos)) {
            world.destroyBlock(pos, true);
            return;
        }
        if (state.getValue(TOP).booleanValue()) {
            BlockPos up = pos.above();
            boolean grow = world.isEmptyBlock(up);
            if (grow) {
                int length = 1;
                while (world.getBlockState(pos.below(length)).is(this)) length++;
                boolean isFertile = world.getBlockState(pos.below(length)).is(NetherSeedlings.FERTILE);
                if (isFertile)
                    length -= 2;
                grow = (length < 3) && (isFertile ? (random.nextInt(8) == 0) : (random.nextInt(16) == 0));
                if (grow) {
                    world.setBlockAndUpdate( up, defaultBlockState());
                    world.setBlockAndUpdate( pos, defaultBlockState().setValue(TOP, false));
                }
            }
        }
    }
}
