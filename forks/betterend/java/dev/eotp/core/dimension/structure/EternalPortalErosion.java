package dev.eotp.core.dimension.structure;
import dev.eotp.core.dimension.ForkContent;

import com.google.common.collect.Sets;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public class EternalPortalErosion {
    private static final Direction[] DIR = new Direction[]{Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};

    public static void erode(WorldGenLevel world, BoundingBox bounds, int iterations, RandomSource random) {
        Direction[] dirs = DIR.clone();
        BlockPos.MutableBlockPos mut = new BlockPos.MutableBlockPos();
        boolean canDestruct = true;
        for (int i = 0; i < iterations; ++i) {
            for (int x = bounds.minX(); x <= bounds.maxX(); ++x) {
                mut.setX(x);
                block2: for (int z = bounds.minZ(); z <= bounds.maxZ(); ++z) {
                    mut.setZ(z);
                    for (int y = bounds.maxY(); y >= bounds.minY(); --y) {
                        mut.setY(y);
                        BlockState state = world.getBlockState((BlockPos)mut);
                        boolean ignore = EternalPortalErosion.ignore(state, world, (BlockPos)mut);
                        if (canDestruct && invulnerable((BlockState)state, (BlockGetter)world, (BlockPos)mut) && random.nextInt(8) == 0 && world.isEmptyBlock(mut.below(2))) {
                            int r = random.nextIntBetweenInclusive(1,4);
                            int cx = mut.getX();
                            int cy = mut.getY();
                            int cz = mut.getZ();
                            int x1 = cx - r;
                            int y1 = cy - r;
                            int z1 = cz - r;
                            int x2 = cx + r;
                            int y2 = cy + r;
                            int z2 = cz + r;
                            for (int px = x1; px <= x2; ++px) {
                                int dx = px - cx;
                                dx *= dx;
                                mut.setX(px);
                                for (int py = y1; py <= y2; ++py) {
                                    int dy = py - cy;
                                    dy *= dy;
                                    mut.setY(py);
                                    for (int pz = z1; pz <= z2; ++pz) {
                                        int dz = pz - cz;
                                        dz *= dz;
                                        mut.setZ(pz);
                                        if (!bounds.isInside(mut) || dx + dy + dz > r || !invulnerable((BlockState)world.getBlockState((BlockPos)mut), (BlockGetter)world, (BlockPos)mut)) continue;
                                        world.setBlock(mut,Blocks.AIR.defaultBlockState(),18);
                                    }
                                }
                            }
                            mut.setX(cx);
                            mut.setY(cy);
                            mut.setZ(cz);
                            canDestruct = false;
                            continue;
                        }
                        if (ignore) continue;
                        if (!state.isAir() && random.nextBoolean()) {
                            net.minecraft.Util.shuffle(java.util.Arrays.asList(dirs),random);
                            block7: for (Direction dir : dirs) {
                                if (!world.isEmptyBlock(mut.relative((Direction)dir)) || !world.isEmptyBlock(mut.below().relative((Direction)dir))) continue;
                                world.setBlock(mut,Blocks.AIR.defaultBlockState(),18);
                                mut.move((Direction)dir).move(Direction.DOWN);
                                int py = mut.getY();
                                while (py >= bounds.minY() - 10) {
                                    mut.setY(py - 1);
                                    if (!world.isEmptyBlock((BlockPos)mut)) {
                                        mut.setY(py);
                                        world.setBlock(mut,state,18);
                                        continue block2;
                                    }
                                    --py;
                                }
                            }
                            continue block2;
                        }
                        if (random.nextInt(8) != 0 || invulnerable((BlockState)world.getBlockState(mut.above()), (BlockGetter)world, (BlockPos)mut)) continue;
                        world.setBlock(mut,Blocks.AIR.defaultBlockState(),18);
                    }
                }
            }
        }
        for (int x = bounds.minX(); x <= bounds.maxX(); ++x) {
            mut.setX(x);
            for (int z = bounds.minZ(); z <= bounds.maxZ(); ++z) {
                mut.setZ(z);
                block11: for (int y = bounds.maxY(); y >= bounds.minY(); --y) {
                    mut.setY(y);
                    BlockState state = world.getBlockState((BlockPos)mut);
                    if (EternalPortalErosion.ignore(state, world, (BlockPos)mut) || !world.isEmptyBlock(mut.below())) continue;
                    world.setBlock(mut,Blocks.AIR.defaultBlockState(),18);
                    for (int py = mut.getY(); py >= bounds.minY() - 10; --py) {
                        mut.setY(py - 1);
                        if (world.isEmptyBlock((BlockPos)mut)) continue;
                        mut.setY(py);
                        world.setBlock(mut,state,18);
                        continue block11;
                    }
                }
            }
        }
    }

    private static final net.minecraft.tags.TagKey<Block> END_STONES=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,dev.eotp.core.dimension.ForkContent.id("betterend/end_stones"));
    static boolean terrain(BlockState state){return state.is(Blocks.END_STONE)||state.is(END_STONES)||state.is(BlockTags.NYLIUM);}
    private static boolean invulnerable(BlockState state,BlockGetter world,BlockPos pos){return state.getDestroySpeed(world,pos)<0;}
    private static boolean ignore(BlockState state, WorldGenLevel world, BlockPos pos) {
        if (state.is(END_STONES) || state.is(BlockTags.NYLIUM)) {
            return true;
        }
        return !state.instrument().equals((Object)NoteBlockInstrument.BASEDRUM) || invulnerable((BlockState)state, (BlockGetter)world, (BlockPos)pos);
    }

    public static void cover(WorldGenLevel world, BoundingBox bounds, RandomSource random, BlockState defaultBlock) {
        BlockPos.MutableBlockPos mut = new BlockPos.MutableBlockPos();
        for (int x = bounds.minX(); x <= bounds.maxX(); ++x) {
            mut.setX(x);
            for (int z = bounds.minZ(); z <= bounds.maxZ(); ++z) {
                mut.setZ(z);
                BlockState top = defaultBlock;
                if (top == null) continue;
                for (int y = bounds.maxY(); y >= bounds.minY(); --y) {
                    mut.setY(y);
                    BlockState state = world.getBlockState((BlockPos)mut);
                    if (!terrain(state) || world.getBlockState(mut.above()).isSolid()) continue;
                    world.setBlock(mut,top,18);
                }
            }
        }
    }
}
