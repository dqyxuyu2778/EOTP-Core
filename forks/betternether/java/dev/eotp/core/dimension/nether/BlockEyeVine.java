package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class BlockEyeVine extends dev.eotp.core.dimension.ecology.nativeblocks.BaseVineBlock {
    public BlockEyeVine() {
        super(
                Properties.ofFullCopy(Blocks.VINE).noCollission().mapColor(MapColor.COLOR_RED),
                9,
                2
        );
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ItemStack getCloneItemStack(LevelReader world, BlockPos pos, BlockState state) {
        return new ItemStack(NetherBlocksHelper.block("betternether:betternether/eye_seed"));
    }

}
