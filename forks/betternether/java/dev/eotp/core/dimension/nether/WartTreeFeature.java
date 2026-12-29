package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ForkContent;


import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class WartTreeFeature extends net.minecraft.world.level.levelgen.feature.Feature<net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration> {
    private static final BlockState WART_BLOCK = Blocks
            .NETHER_WART_BLOCK
            .defaultBlockState();

    private static final Direction[] HORIZONTAL = HorizontalDirectionalBlock
            .FACING
            .getPossibleValues()
            .toArray(new Direction[]{});

    public WartTreeFeature() {
        super(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC);
    }

    @Override public boolean place(net.minecraft.world.level.levelgen.feature.FeaturePlaceContext<net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration> context) {
        return context.level().getBlockState(context.origin().below()).is(Blocks.SOUL_SAND) && grow(context.level(),context.origin(),context.random());
    }
    public static boolean grow(ServerLevelAccessor world, BlockPos pos, RandomSource random) {
        var workPos = new BlockPos.MutableBlockPos();
        if (world.isEmptyBlock(pos.above(1)) && world.isEmptyBlock(pos.above(2))) {
            if (world.isEmptyBlock(pos.above(2).north())
                    && world.isEmptyBlock(pos.above(2).south())
                    && world.isEmptyBlock(pos.above(2).east())
                    && world.isEmptyBlock(pos.above(2).west()))
                if (world.isEmptyBlock(pos.above(3).north(2))
                        && world.isEmptyBlock(pos.above(3).south(2))
                        && world.isEmptyBlock(pos.above(3).east(2))
                        && world.isEmptyBlock(pos.above(3).west(2))) {
                    int height = 5 + random.nextInt(5);
                    int h2 = height - 1;
                    int width = (height >>> 2) + 1;
                    int offset = width >>> 1;
                    List<BlockPos> seedBlocks = new ArrayList<>();
                    for (int x = 0; x < width; x++) {
                        int px = x + pos.getX() - offset;
                        for (int z = 0; z < width; z++) {
                            int pz = z + pos.getZ() - offset;
                            for (int y = 0; y < height; y++) {
                                int py = y + pos.getY();
                                workPos.set(px, py, pz);
                                if (isReplaceable(world.getBlockState(workPos))) {
                                    if (y == 0 && !isReplaceable(world.getBlockState(workPos.below())))
                                        world.setBlock(workPos, wood("wart_roots").defaultBlockState(), 3);
                                    else if (y < h2)
                                        world.setBlock(workPos, wood("wart_log").defaultBlockState(), 3);
                                    else
                                        world.setBlock(workPos, WART_BLOCK, 3);
                                    if (random.nextInt(8) == 0) {
                                        Direction dir = HORIZONTAL[random.nextInt(HORIZONTAL.length)];
                                        seedBlocks.add(new BlockPos(workPos).relative(dir));
                                    }
                                }
                            }
                        }
                    }

                    for (int x = 0; x < width; x++) {
                        int px = x + pos.getX() - offset;
                        for (int z = 0; z < width; z++) {
                            int pz = z + pos.getZ() - offset;
                            for (int y = 1; y < height >> 1; y++) {
                                int py = pos.getY() - y;
                                workPos.set(px, py, pz);
                                if (isReplaceable(world.getBlockState(workPos))) {
                                    if (isReplaceable(world.getBlockState(workPos.below())))
                                        world.setBlock(workPos, wood("wart_log").defaultBlockState(), 3);
                                    else {
                                        world.setBlock(workPos, wood("wart_roots").defaultBlockState(), 3);
                                        break;
                                    }
                                }
                            }
                        }
                    }

                    int headWidth = width + 2;
                    offset++;
                    height = height - width - 1 + pos.getY();
                    for (int x = 0; x < headWidth; x++) {
                        int px = x + pos.getX() - offset;
                        for (int z = 0; z < headWidth; z++) {
                            if (x != z && x != (headWidth - z - 1)) {
                                int pz = z + pos.getZ() - offset;
                                for (int y = 0; y < width; y++) {
                                    int py = y + height;
                                    workPos.set(px, py, pz);
                                    if (world.isEmptyBlock(workPos)) {
                                        world.setBlock(workPos, WART_BLOCK, 3);
                                        for (int i = 0; i < 4; i++)
                                            seedBlocks.add(new BlockPos(workPos).relative(Direction.values()[random.nextInt(
                                                    6)]));
                                    }
                                }
                            }
                        }
                    }
                    for (BlockPos pos2 : seedBlocks)
                        placeRandomSeed(world, pos2);
                }
            return true;
        }
        return false;
    }

    private static void placeRandomSeed(LevelAccessor world, BlockPos pos) {
        BlockState seed = HiveContent.SEED.get().defaultBlockState();
        if (isReplaceable(world.getBlockState(pos))) {
            if (isWart(world.getBlockState(pos.above())))
                seed = seed.setValue(BlockWartSeed.FACING, Direction.DOWN);
            else if (isWart(world.getBlockState(pos.below())))
                seed = seed.setValue(BlockWartSeed.FACING, Direction.UP);
            else if (isWart(world.getBlockState(pos.north())))
                seed = seed.setValue(BlockWartSeed.FACING, Direction.SOUTH);
            else if (isWart(world.getBlockState(pos.south())))
                seed = seed.setValue(BlockWartSeed.FACING, Direction.NORTH);
            else if (isWart(world.getBlockState(pos.east())))
                seed = seed.setValue(BlockWartSeed.FACING, Direction.WEST);
            else if (isWart(world.getBlockState(pos.west())))
                seed = seed.setValue(BlockWartSeed.FACING, Direction.EAST);
            world.setBlock(pos, seed, 3);
        }
    }

    private static boolean isReplaceable(BlockState state) {
        Block block = state.getBlock();
        return state.canBeReplaced() ||
                block == Blocks.AIR ||
                block == HiveContent.SEED.get() ||
                block == Blocks.NETHER_WART;
    }

    private static Block wood(String name) {return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ForkContent.basic("betternether/"+name));}

    private static boolean isWart(BlockState state) {
        return state == WART_BLOCK
                || state.getBlock() == wood("wart_log")
                || state.getBlock() == wood("wart_bark");
    }

}
