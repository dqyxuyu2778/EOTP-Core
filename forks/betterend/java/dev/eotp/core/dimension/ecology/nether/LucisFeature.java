package dev.eotp.core.dimension.ecology.nether;
import dev.eotp.core.dimension.eden.MHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import java.util.function.Supplier;

public class LucisFeature extends ContextFeature<NoneFeatureConfiguration> {

    private static final Supplier<BlockState> CENTER = () -> baseState("center");
    private static final Supplier<BlockState> SIDE = () -> baseState("side");
    private static final Supplier<BlockState> CORNER = () -> baseState("corner");

    public LucisFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    protected boolean place(
            ServerLevelAccessor world,
            BlockPos pos,
            RandomSource random,
            NoneFeatureConfiguration config,
            int MAX_HEIGHT,
            StructureGeneratorThreadContext context
    ) {
        return grow(world, pos, random, false);
    }

    protected boolean grow(
            ServerLevelAccessor world,
            BlockPos pos,
            RandomSource random,
            boolean force
    ) {
        if (force || canGenerate(world, pos)) {

            if (random.nextInt(3) == 0) {
                if (canReplace(world.getBlockState(pos)))
                    NetherBlocksHelper.setWithUpdate(world, pos, CENTER.get());
                if (canReplace(world.getBlockState(pos.north())))
                    NetherBlocksHelper.setWithUpdate(
                            world,
                            pos.north(),
                            SIDE.get().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                    );
                if (canReplace(world.getBlockState(pos.south())))
                    NetherBlocksHelper.setWithUpdate(
                            world,
                            pos.south(),
                            SIDE.get().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                    );
                if (canReplace(world.getBlockState(pos.east())))
                    NetherBlocksHelper.setWithUpdate(
                            world,
                            pos.east(),
                            SIDE.get().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
                    );
                if (canReplace(world.getBlockState(pos.west())))
                    NetherBlocksHelper.setWithUpdate(
                            world,
                            pos.west(),
                            SIDE.get().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
                    );

                if (canReplace(world.getBlockState(pos.north().east())))
                    NetherBlocksHelper.setWithUpdate(
                            world,
                            pos.north().east(),
                            CORNER.get().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                    );
                if (canReplace(world.getBlockState(pos.north().west())))
                    NetherBlocksHelper.setWithUpdate(
                            world,
                            pos.north().west(),
                            CORNER.get().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
                    );
                if (canReplace(world.getBlockState(pos.south().east())))
                    NetherBlocksHelper.setWithUpdate(
                            world,
                            pos.south().east(),
                            CORNER.get().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
                    );
                if (canReplace(world.getBlockState(pos.south().west())))
                    NetherBlocksHelper.setWithUpdate(
                            world,
                            pos.south().west(),
                            CORNER.get().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                    );
            } else {
                BlockState state = world.getBlockState(pos);
                if (state.getBlock() == NetherBlocksHelper.block("betternether:betternether/lucis_spore")) {
                    if (state.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.SOUTH) pos = pos.north();
                    else if (state.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.WEST) pos = pos.east();
                } else {
                    if (!world.getBlockState(pos.north()).isAir()) {
                        pos = pos.north();
                    } else if (!world.getBlockState(pos.east()).isAir()) {
                        pos = pos.east();
                    }
                }

                if (canReplace(world.getBlockState(pos)))
                    NetherBlocksHelper.setWithUpdate(world, pos, CORNER.get().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                if (canReplace(world.getBlockState(pos.west()))) NetherBlocksHelper.setWithUpdate(
                        world,
                        pos.west(),
                        CORNER.get().setValue(
                                BlockStateProperties.HORIZONTAL_FACING,
                                Direction.EAST
                        )
                );
                if (canReplace(world.getBlockState(pos.south()))) NetherBlocksHelper.setWithUpdate(
                        world,
                        pos.south(),
                        CORNER.get().setValue(
                                BlockStateProperties.HORIZONTAL_FACING,
                                Direction.WEST
                        )
                );
                if (canReplace(world.getBlockState(pos.south().west()))) NetherBlocksHelper.setWithUpdate(
                        world,
                        pos.south().west(),
                        CORNER.get().setValue(
                                BlockStateProperties.HORIZONTAL_FACING,
                                Direction.NORTH
                        )
                );
            }
            return true;
        }
        return false;
    }

    private boolean canReplace(BlockState state) {
        return state.getBlock() == NetherBlocksHelper.block("betternether:betternether/lucis_spore") || state.canBeReplaced();
    }

    private boolean canGenerate(ServerLevelAccessor world, BlockPos pos) {
        BlockState state;
        for (Direction dir : HorizontalDirectionalBlock.FACING.getPossibleValues())
            if (NetherBlocksHelper.isNetherrack(state = world.getBlockState(pos.relative(dir))) || java.util.Set.of(NetherBlocksHelper.block("betternether:betternether/basic/anchor_tree_bark"), NetherBlocksHelper.block("betternether:betternether/basic/anchor_tree_log")).contains(
                    state.getBlock()))
                return true;
        return false;
    }

    public boolean grow(
            ServerLevelAccessor level,
            BlockPos pos,
            RandomSource random,
            NoneFeatureConfiguration configuration
    ) {
        return grow(level, pos, random, true);
    }

    private static BlockState baseState(String shape) {
        return NetherBlocksHelper.block("betternether:betternether/lucis_mushroom").defaultBlockState().setValue(dev.eotp.core.dimension.nether.BlockLucisMushroom.SHAPE, dev.eotp.core.dimension.nether.BlockLucisMushroom.SHAPE.getValue(shape).orElseThrow());
    }
}
