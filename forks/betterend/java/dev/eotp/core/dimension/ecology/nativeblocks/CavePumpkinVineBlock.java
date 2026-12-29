package dev.eotp.core.dimension.ecology.nativeblocks;
import dev.eotp.core.dimension.ecology.PlantStates;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;


import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CavePumpkinVineBlock extends EndGarden {
    public CavePumpkinVineBlock() {
        super(Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.WEEPING_VINES).mapColor(MapColor.TERRACOTTA_ORANGE));
    }

    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);

    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        BlockPos above = pos.above();
        return world.getBlockState(above).isFaceSturdy(world, above, Direction.DOWN) || world.getBlockState(above).is(net.minecraft.tags.BlockTags.LEAVES);
    }

    @Override
    public void performBonemeal(ServerLevel world, RandomSource random, BlockPos pos, BlockState state) {
        int age = state.getValue(BlockStateProperties.AGE_3);
        BlockState down = world.getBlockState(pos.below());
        if (down.canBeReplaced() || (down.is(EndGarden.block("betterend:betterend/cave_pumpkin")) && down.getValue(PlantStates.SMALL))) {
            if (age < 3) {
                world.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.AGE_3, age + 1));
            }
            if (age == 2) {
                world.setBlockAndUpdate(
                        pos.below(),
                        EndGarden.block("betterend:betterend/cave_pumpkin").defaultBlockState().setValue(PlantStates.SMALL, true)
                );
            } else if (age == 3) {
                world.setBlockAndUpdate(pos.below(), EndGarden.block("betterend:betterend/cave_pumpkin").defaultBlockState());
            }
        }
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
        state = super.updateShape(state, facing, neighborState, world, pos, neighborPos);
        if (state.is(this) && state.getValue(BlockStateProperties.AGE_3) > 1) {
            BlockState down = world.getBlockState(pos.below());
            if (!down.is(EndGarden.block("betterend:betterend/cave_pumpkin"))) {
                state = state.setValue(BlockStateProperties.AGE_3, 1);
            }
        }
        return state;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return SHAPE;
    }

}
