package dev.eotp.core.dimension.end;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import com.google.common.collect.Sets;

import java.util.Set;

final class ShipErosion {
    static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> END_STONES =
        net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
            net.minecraft.resources.ResourceLocation.parse("betterend:betterend/end_stones"));
    private static final Direction[] DIRECTIONS = Direction.values();

    public static void erodeIntense(WorldGenLevel world, BoundingBox bounds, RandomSource random) {
        MutableBlockPos mut = new MutableBlockPos();
        MutableBlockPos mut2 = new MutableBlockPos();
        int minY = bounds.minY() - 10;
        for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
            mut.setX(x);
            for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                mut.setZ(z);
                for (int y = bounds.maxY(); y >= bounds.minY(); y--) {
                    mut.setY(y);
                    BlockState state = world.getBlockState(mut);
                    if (!ignore(state, world, mut)) {
                        if (random.nextInt(6) == 0) {
                            world.setBlock(mut, Blocks.AIR.defaultBlockState(), 2);
                            if (random.nextBoolean()) {
                                int px = net.minecraft.util.Mth.floor(random.nextGaussian() * 2 + x + 0.5);
                                int pz = net.minecraft.util.Mth.floor(random.nextGaussian() * 2 + z + 0.5);
                                mut2.set(px, y, pz);
                                if (!bounds.isInside(mut2)) continue;
                                while (world.getBlockState(mut2).canBeReplaced() && mut2.getY() > minY) {
                                    mut2.setY(mut2.getY() - 1);
                                }
                                if (!world.getBlockState(mut2).isAir() && state.canSurvive(world, mut2)) {
                                    mut2.setY(mut2.getY() + 1);
                                    world.setBlock(mut2, state, 2);
                                }
                            }
                        } else if (random.nextInt(8) == 0) {
                            world.setBlock(mut, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        drop(world, bounds);
    }

    private static void drop(WorldGenLevel world, BoundingBox bounds) {
        MutableBlockPos mut = new MutableBlockPos();

        Set<BlockPos> blocks = Sets.newHashSet();
        Set<BlockPos> edge = Sets.newHashSet();
        Set<BlockPos> add = Sets.newHashSet();

        for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
            mut.setX(x);
            for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                mut.setZ(z);
                for (int y = bounds.minY(); y <= bounds.maxY(); y++) {
                    mut.setY(y);
                    BlockState state = world.getBlockState(mut);
                    if (!ignore(state, world, mut) && isTerrainNear(world, mut)) {
                        edge.add(mut.immutable());
                    }
                }
            }
        }

        if (edge.isEmpty()) {
            return;
        }

        while (!edge.isEmpty()) {
            for (BlockPos center : edge) {
                for (Direction dir : DIRECTIONS) {
                    BlockState state = world.getBlockState(center);
                    if (state.isCollisionShapeFullBlock(world, center)) {
                        mut.set(center).move(dir);
                        if (bounds.isInside(mut)) {
                            state = world.getBlockState(mut);
                            if (!ignore(state, world, mut) && !blocks.contains(mut)) {
                                add.add(mut.immutable());
                            }
                        }
                    }
                }
            }

            blocks.addAll(edge);
            edge.clear();
            edge.addAll(add);
            add.clear();
        }

        int minY = bounds.minY() - 10;
        for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
            mut.setX(x);
            for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                mut.setZ(z);
                for (int y = bounds.minY(); y <= bounds.maxY(); y++) {
                    mut.setY(y);
                    BlockState state = world.getBlockState(mut);
                    if (!ignore(state, world, mut) && !blocks.contains(mut)) {
                        world.setBlock(mut, Blocks.AIR.defaultBlockState(), 2);
                        while (world.getBlockState(mut).canBeReplaced() && mut.getY() > minY) {
                            mut.setY(mut.getY() - 1);
                        }
                        if (mut.getY() > minY) {
                            mut.setY(mut.getY() + 1);
                            world.setBlock(mut, state, 2);
                        }
                    }
                }
            }
        }
    }

    private static boolean ignore(BlockState state, WorldGenLevel world, BlockPos pos) {
        if (state.is(END_STONES) || state.is(BlockTags.NYLIUM)) {
            return true;
        }

        //NoteBlockInstrument.BASEDRUM this is basically what Material.STONE was previously
        return !state.instrument().equals(NoteBlockInstrument.BASEDRUM)
                || state.getDestroySpeed(world, pos) < 0;
    }

    private static boolean isTerrainNear(WorldGenLevel world, BlockPos pos) {
        for (Direction dir : DIRECTIONS) {
            if (world.getBlockState(pos.relative(dir)).is(END_STONES)) {
                return true;
            }
        }
        return false;
    }

}
