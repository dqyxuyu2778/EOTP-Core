package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;

import net.minecraft.world.level.block.state.BlockBehaviour;

public class FilaluxBlock extends BaseVineBlock {
    public FilaluxBlock() {
        super(15, true, p -> p.offsetType(BlockBehaviour.OffsetType.NONE));
    }
}
