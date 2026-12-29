package dev.eotp.core.dimension.ecology.nether;
import dev.eotp.core.dimension.eden.MHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class WillowTreeFeature extends ContextFeature<NoneFeatureConfiguration> {
    private static final Direction[] HOR = HorizontalDirectionalBlock
            .FACING
            .getPossibleValues()
            .toArray(new Direction[]{});

    public WillowTreeFeature() {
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
        if (!NetherBlocksHelper.isNetherGround(world.getBlockState(pos.below())))
            return false;
        return grow(world, pos, random);
    }

    protected boolean grow(
            ServerLevelAccessor world,
            BlockPos pos,
            RandomSource random
    ) {
        int h2 = 5 + random.nextInt(3);

        int mh = NetherBlocksHelper.upRay(world, pos.above(), h2);
        if (mh < 5)
            return false;

        h2 = Math.min(h2, mh);

        final Block trunk = NetherBlocksHelper.block("betternether:betternether/willow_trunk");
        NetherBlocksHelper.setWithUpdate(
                world,
                pos,
                trunk.defaultBlockState()
                     .setValue(dev.eotp.core.dimension.ecology.BlocksHelper.SHAPE, "bottom")
        );
        for (int h = 1; h < h2; h++)
            if (world.isEmptyBlock(pos.above(h)))
                NetherBlocksHelper.setWithUpdate(
                        world,
                        pos.above(h),
                        trunk.defaultBlockState()
                             .setValue(dev.eotp.core.dimension.ecology.BlocksHelper.SHAPE, "middle")
                );
        if (world.isEmptyBlock(pos.above(h2)))
            NetherBlocksHelper.setWithUpdate(
                    world,
                    pos.above(h2),
                    trunk.defaultBlockState()
                         .setValue(dev.eotp.core.dimension.ecology.BlocksHelper.SHAPE, "top")
            );

        for (int i = 0; i < 4; i++)
            branch(world, pos.above(h2).relative(HOR[i]), 3 + random.nextInt(2), random, HOR[i], pos.above(h2), 0);

        NetherBlocksHelper.setWithUpdate(world, pos.above(h2 + 1), NetherBlocksHelper.block("betternether:betternether/willow_leaves").defaultBlockState().setValue(
                BlockStateProperties.FACING, Direction.UP).setValue(LeavesBlock.PERSISTENT, true));
        for (int i = 0; i < 4; i++)
            NetherBlocksHelper.setWithUpdate(
                    world,
                    pos.above(h2 + 1).relative(HOR[i]),
                    NetherBlocksHelper.block("betternether:betternether/willow_leaves").defaultBlockState()
                                              .setValue(BlockStateProperties.FACING, HOR[i])
                                              .setValue(LeavesBlock.PERSISTENT, true)
            );

        return true;
    }

    private void branch(
            ServerLevelAccessor world,
            BlockPos pos,
            int length,
            RandomSource random,
            Direction direction,
            BlockPos center,
            int level
    ) {
        if (level > 5)
            return;
        BlockPos.MutableBlockPos bpos = new BlockPos.MutableBlockPos().set(pos);
        NetherBlocksHelper.setWithUpdate(
                world,
                bpos,
                NetherBlocksHelper.block("betternether:betternether/willow_leaves").defaultBlockState()
                                          .setValue(BlockStateProperties.FACING, direction)
                                          .setValue(LeavesBlock.PERSISTENT, true)
        );
        vine(world, pos.below(), 1 + random.nextInt(1));
        Direction preDir = direction;
        int l2 = length * length;
        for (int i = 0; i < l2; i++) {
            Direction dir = random.nextInt(3) > 0
                    ? preDir
                    : random.nextBoolean()
                            ? preDir.getClockWise()
                            : preDir.getCounterClockWise();// HOR[random.nextInt(4)];
            BlockPos p = bpos.relative(dir);
            if (world.isEmptyBlock(p)) {
                bpos.set(p);
                if (bpos.distManhattan(center) > length)
                    break;
                NetherBlocksHelper.setWithUpdate(
                        world,
                        bpos,
                        NetherBlocksHelper.block("betternether:betternether/willow_leaves").defaultBlockState()
                                                  .setValue(BlockStateProperties.FACING, dir)
                                                  .setValue(LeavesBlock.PERSISTENT, true)
                );

                if (random.nextBoolean()) {
                    NetherBlocksHelper.setWithUpdate(
                            world,
                            bpos.above(),
                            NetherBlocksHelper.block("betternether:betternether/willow_leaves").defaultBlockState()
                                                      .setValue(
                                                              BlockStateProperties.FACING,
                                                              Direction.UP
                                                      )
                                                      .setValue(LeavesBlock.PERSISTENT, true)
                    );
                }

                if (random.nextInt(3) == 0) {
                    bpos.setY(bpos.getY() - 1);
                    NetherBlocksHelper.setWithUpdate(
                            world,
                            bpos,
                            NetherBlocksHelper.block("betternether:betternether/willow_leaves").defaultBlockState()
                                                      .setValue(
                                                              BlockStateProperties.FACING,
                                                              Direction.DOWN
                                                      )
                                                      .setValue(LeavesBlock.PERSISTENT, true)
                    );
                }

                if (random.nextBoolean())
                    vine(world, bpos.below(), 1 + random.nextInt(4));

                if (random.nextBoolean()) {
                    Direction right = dir.getClockWise();
                    BlockPos p2 = bpos.relative(right);
                    if (world.isEmptyBlock(p2))
                        branch(world, p2, length, random, right, center, level + 1);
                    right = right.getOpposite();
                    p2 = bpos.relative(right);
                    if (world.isEmptyBlock(p2))
                        branch(world, p2, length, random, right, center, level + 1);
                }

                Direction dir2 = HOR[random.nextInt(4)];
                BlockPos p2 = bpos.relative(dir2);
                if (world.isEmptyBlock(p2))
                    NetherBlocksHelper.setWithUpdate(
                            world,
                            p2,
                            NetherBlocksHelper.block("betternether:betternether/willow_leaves").defaultBlockState()
                                                      .setValue(BlockStateProperties.FACING, dir2)
                                                      .setValue(LeavesBlock.PERSISTENT, true)
                    );

                preDir = dir;
            }
        }

        if (random.nextBoolean()) {
            if (world.isEmptyBlock(bpos))
                NetherBlocksHelper.setWithUpdate(
                        world,
                        bpos,
                        NetherBlocksHelper.block("betternether:betternether/willow_leaves").defaultBlockState()
                                                  .setValue(BlockStateProperties.FACING, preDir)
                );
        }
    }

    private void vine(ServerLevelAccessor world, BlockPos pos, int length) {
        if (!world.isEmptyBlock(pos))
            return;

        final Block branch = NetherBlocksHelper.block("betternether:betternether/willow_branch");
        for (int i = 0; i < length; i++) {
            BlockPos p = pos.below(i);
            if (world.isEmptyBlock(p.below()))
                NetherBlocksHelper.setWithUpdate(
                        world,
                        p,
                        branch.defaultBlockState()
                              .setValue(
                                      dev.eotp.core.dimension.nether.BlockWillowBranch.SHAPE, dev.eotp.core.dimension.nether.BlockWillowBranch.SHAPE.getValue("middle").orElseThrow())
                );
            else {
                NetherBlocksHelper.setWithUpdate(
                        world,
                        p,
                        branch.defaultBlockState()
                              .setValue(
                                      dev.eotp.core.dimension.nether.BlockWillowBranch.SHAPE, dev.eotp.core.dimension.nether.BlockWillowBranch.SHAPE.getValue("end").orElseThrow())
                );
                return;
            }
        }
        NetherBlocksHelper.setWithUpdate(
                world,
                pos.below(length),
                branch.defaultBlockState()
                      .setValue(dev.eotp.core.dimension.nether.BlockWillowBranch.SHAPE, dev.eotp.core.dimension.nether.BlockWillowBranch.SHAPE.getValue("end").orElseThrow())
        );
    }

    public boolean grow(
            ServerLevelAccessor level,
            BlockPos pos,
            RandomSource random,
            NoneFeatureConfiguration configuration
    ) {
        return grow(level, pos, random);
    }
}
