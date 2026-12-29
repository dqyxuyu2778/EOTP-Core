package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;

import net.minecraft.world.level.block.state.BlockState;

public class CharniaBlock extends UnderwaterPlantBlock {
    public CharniaBlock() {
        super(
                Properties.ofFullCopy(Blocks.SEAGRASS)
        );
    }

    @Override
    protected boolean isTerrain(BlockState state) {
        return state.isSolid();
    }
}
