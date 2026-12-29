package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

public class EndUnderwaterWallPlantBlock extends BaseUnderwaterWallPlantBlock {

    public EndUnderwaterWallPlantBlock(MapColor color) {
        super(Properties.ofFullCopy(Blocks.SEAGRASS).offsetType(OffsetType.NONE).mapColor(color));
    }

    @Override
    public boolean isTerrain(BlockState state) {
        return true;
    }
}
