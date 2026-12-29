package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public class BlueVineBlock extends UpDownPlantBlock {
    public static final net.minecraft.world.level.block.state.properties.Property<String> SHAPE = BlocksHelper.SHAPE;

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(SHAPE);
    }

    @Override
    protected boolean isTerrain(BlockState state) {
        return state.getBlock() == NetherBlocksHelper.block("betterend:betterend/end_moss") || state.getBlock() == NetherBlocksHelper.block("betterend:betterend/basic/end_mycelium");
    }
}
