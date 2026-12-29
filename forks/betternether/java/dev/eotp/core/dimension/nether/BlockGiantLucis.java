package dev.eotp.core.dimension.nether;
import net.minecraft.world.level.block.*;

import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

public class BlockGiantLucis extends HugeMushroomBlock {
    public BlockGiantLucis() {
        super(Properties.ofFullCopy(Blocks.MUSHROOM_STEM).mapColor(MapColor.COLOR_YELLOW)
                .requiresCorrectToolForDrops()
                .lightLevel((bs) -> 15)
                .sound(SoundType.WOOD)
                .strength(1F));
    }

}
