package dev.eotp.core.dimension.nether;
import net.minecraft.world.level.block.*;

import net.minecraft.world.level.material.MapColor;

public class BlockNeonEquisetum extends dev.eotp.core.dimension.ecology.nativeblocks.BaseVineBlock.Growing {
    public BlockNeonEquisetum() {
        super(
                Properties.ofFullCopy(Blocks.WARPED_ROOTS)
                        .mapColor(MapColor.COLOR_GREEN)
                        .lightLevel(s -> 15)
                        .offsetType(OffsetType.XZ)
                        .randomTicks()
                        .instabreak(),
                32,
                2,
                128
        );
    }

}
