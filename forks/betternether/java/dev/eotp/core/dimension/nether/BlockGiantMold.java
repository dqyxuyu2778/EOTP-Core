package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class BlockGiantMold extends Block {
    private static final VoxelShape TOP_SHAPE = box(2, 2, 2, 14, 14, 14);
    private static final VoxelShape MIDDLE_SHAPE = box(5, 0, 5, 11, 16, 11);
    public static final net.minecraft.world.level.block.state.properties.Property<String> SHAPE = dev.eotp.core.dimension.ecology.BlocksHelper.SHAPE;

    public BlockGiantMold() {
        super(Properties.ofFullCopy(Blocks.WARPED_STEM).mapColor(MapColor.COLOR_GRAY).noOcclusion().strength(1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(SHAPE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return state.getValue(SHAPE).equals("top") ? TOP_SHAPE : MIDDLE_SHAPE;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ItemStack getCloneItemStack(LevelReader world, BlockPos pos, BlockState state) {
        String shape = state.getValue(SHAPE);
        return shape.equals("top")
                ? new ItemStack(NetherBlocksHelper.block("betternether:betternether/giant_mold_sapling"))
                : new ItemStack(NetherBlocksHelper.block("betternether:betternether/basic/nether_mushroom_stem"));
    }

    @Override
    public BlockState updateShape(
            BlockState state,
            Direction facing,
            BlockState neighborState,
            LevelAccessor world,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        switch (state.getValue(SHAPE)) {
            case "bottom":
                return state;
            case "middle":
            case "top":
            default:
                return world.getBlockState(pos.below()).getBlock() == this ? state : Blocks.AIR.defaultBlockState();
        }
    }
}
