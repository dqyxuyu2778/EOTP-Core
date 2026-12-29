package dev.eotp.core.dimension.ecology.nativeblocks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;

import net.minecraft.world.level.block.state.BlockBehaviour;

public class UmbrellaTreeClusterEmptyBlock extends Block {
    public static final BooleanProperty NATURAL = dev.eotp.core.dimension.ecology.BlocksHelper.NATURAL;

    public UmbrellaTreeClusterEmptyBlock() {
        super(BlockBehaviour.Properties
                .ofFullCopy(Blocks.NETHER_WART_BLOCK)
                .mapColor(MapColor.COLOR_PURPLE)
                .randomTicks()
        );
        registerDefaultState(stateDefinition.any().setValue(NATURAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(NATURAL);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (state.getValue(NATURAL) && random.nextInt(16) == 0) {
            world.setBlockAndUpdate(
                    pos,
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/umbrella_tree_cluster")).defaultBlockState().setValue(UmbrellaTreeClusterBlock.NATURAL, true)
            );
        }
    }
}
