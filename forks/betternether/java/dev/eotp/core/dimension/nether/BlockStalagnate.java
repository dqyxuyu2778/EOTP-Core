package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class BlockStalagnate extends Block {
    private static final VoxelShape SELECT_SHAPE = box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape COLLISION_SHAPE = box(5, 0, 5, 11, 16, 11);
    public static final net.minecraft.world.level.block.state.properties.Property<String> SHAPE = dev.eotp.core.dimension.ecology.BlocksHelper.SHAPE;

    public BlockStalagnate() {
        super(Properties.ofFullCopy(Blocks.WARPED_STEM).mapColor(MapColor.TERRACOTTA_LIGHT_GREEN).noOcclusion());
        this.registerDefaultState(getStateDefinition().any().setValue(SHAPE, "middle"));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return SELECT_SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return COLLISION_SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(SHAPE);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ItemStack getCloneItemStack(LevelReader world, BlockPos pos, BlockState state) {
        return new ItemStack(NetherBlocksHelper.block("betternether:betternether/basic/stalagnate_stem"));
    }
}
