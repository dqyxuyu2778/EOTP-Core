package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.BlocksHelper;

import net.minecraft.world.level.block.state.BlockState;

public class EndWallMushroom extends WallMushroomBlock {

    public EndWallMushroom(int light) {
        super(light);
    }

    @Override
    public boolean isTerrain(BlockState state) {
        return state.is(BlocksHelper.END_STONES);
    }

}
