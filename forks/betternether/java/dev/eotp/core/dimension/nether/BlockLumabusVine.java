package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.function.ToIntFunction;
import org.jetbrains.annotations.NotNull;

public class BlockLumabusVine extends dev.eotp.core.dimension.ecology.nativeblocks.BaseVineBlock {
    private static final VoxelShape MIDDLE_SHAPE = box(4, 0, 4, 12, 16, 12);
    static final VoxelShape BOTTOM_SHAPE = box(2, 4, 2, 14, 16, 14);
    private final String seed;

    public BlockLumabusVine(MapColor color, String seed) {
        super(
                Properties.ofFullCopy(Blocks.VINE).noCollission().mapColor(color)
                        .lightLevel(getLuminance()),
                9,
                1
        );
        this.seed = seed;
    }

    private static ToIntFunction<BlockState> getLuminance() {
        return (blockState) -> blockState.getOptionalValue(SHAPE).orElse("top").equals("bottom")
                ? 15
                : 0;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return state.getValue(SHAPE).equals("bottom") ? BOTTOM_SHAPE : MIDDLE_SHAPE;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public @NotNull ItemStack getCloneItemStack(
            @NotNull LevelReader level,
            @NotNull BlockPos pos,
            @NotNull BlockState state
    ) {
        return new ItemStack(NetherBlocksHelper.block(seed));
    }

}
