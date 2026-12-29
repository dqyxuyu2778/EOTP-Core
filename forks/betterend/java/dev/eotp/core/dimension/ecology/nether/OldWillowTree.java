package dev.eotp.core.dimension.ecology.nether;
import dev.eotp.core.dimension.eden.MHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public class OldWillowTree extends NonOverlappingFeature<NaturalTreeConfiguration> {
    private static final float[] CURVE_X = new float[]{9F, 7F, 1.5F, 0.5F, 3F, 7F};
    private static final float[] CURVE_Y = new float[]{20F, 17F, 12F, 4F, 0F, -2F};
    private static final java.util.function.Supplier<Block[]> WALL_PLANTS = () -> new Block[]{
            NetherBlocksHelper.block("betternether:betternether/wall_moss"),
            NetherBlocksHelper.block("betternether:betternether/wall_moss"),
            NetherBlocksHelper.block("betternether:betternether/wall_mushroom_brown"),
            NetherBlocksHelper.block("betternether:betternether/wall_mushroom_red")
    };


    public OldWillowTree() {
        super(NaturalTreeConfiguration.CODEC);
    }


    @Override
    protected boolean grow(
            ServerLevelAccessor world,
            BlockPos pos,
            RandomSource random,
            NaturalTreeConfiguration config,
            StructureGeneratorThreadContext context
    ) {
        context.BLOCKS.clear();
        // Player-grown trees must not replace surrounding builds. Natural worldgen keeps its
        // terrain-replacement behavior.
        final boolean airOnly = !config.natural;
        world.setBlock(pos, Blocks.AIR.defaultBlockState(), 0);
        float scale = MHelper.randRange(0.7F, 1.3F, random);
        int minCount = scale < 1 ? 3 : 4;
        int maxCount = scale < 1 ? 5 : 7;
        int count = MHelper.randRange(minCount, maxCount, random);
        final BoundingBox blockBox = NetherBlocksHelper.decorationBounds(world, pos);
        for (int n = 0; n < count; n++) {
            float branchSize = MHelper.randRange(0.5F, 1F, random) * scale;
            float angle = n * MHelper.PI2 / count;
            float radius = CURVE_X[0] * branchSize;
            int x1 = Math.round(pos.getX() + radius * (float) Math.cos(angle) + MHelper.randRange(
                    -2F,
                    2F,
                    random
            ) * branchSize);
            int y1 = Math.round(pos.getY() + CURVE_Y[0] * branchSize + MHelper.randRange(-2F, 2F, random) * branchSize);
            int z1 = Math.round(pos.getZ() + radius * (float) Math.sin(angle) + MHelper.randRange(
                    -2F,
                    2F,
                    random
            ) * branchSize);
            float crownR = 10 * branchSize;
            if (crownR < 1.5F) crownR = 1.5F;
                crown(world, new BlockPos(x1, y1 + 1, z1), crownR, random, blockBox, airOnly);

            boolean generate = true;
            for (int i = 1; i < CURVE_X.length && generate; i++) {
                radius = CURVE_X[i] * branchSize;
                int x2 = Math.round(pos.getX() + radius * (float) Math.cos(angle) + MHelper.randRange(
                        -2F,
                        2F,
                        random
                ) * branchSize);
                int y2 = Math.round(pos.getY() + CURVE_Y[i] * branchSize + (CURVE_Y[i] > 0
                        ? MHelper.randRange(
                        -2F,
                        2F,
                        random
                ) * branchSize
                        : 0));
                int z2 = Math.round(pos.getZ() + radius * (float) Math.sin(angle) + MHelper.randRange(
                        -2F,
                        2F,
                        random
                ) * branchSize);

                if (CURVE_Y[i] <= 0) {
                    if (!isGround(world.getBlockState(context.POS.set(x2, y2, z2)))) {
                        boolean noGround = true;
                        for (int d = 1; d < 3; d++) {
                            if (isGround(world.getBlockState(context.POS.set(x2, y2 - d, z2)))) {
                                y2 -= d;
                                noGround = false;
                                break;
                            }
                        }
                        if (noGround) {
                            x2 = pos.getX();
                            y2 = pos.getY();
                            generate = false;
                        }
                    }
                }

                line(world, x1, y1, z1, x2, y2, z2, pos.getY(), context);
                x1 = x2;
                y1 = y2;
                z1 = z2;
            }
        }


        BlockState state;

        for (BlockPos bpos : context.BLOCKS) {
            if (!blockBox.isInside(bpos)) continue;
            state = world.getBlockState(bpos);
            if (airOnly ? state.isAir() : (NetherBlocksHelper.isNetherGround(state) || state.canBeReplaced())) {
                NetherBlocksHelper.setWithUpdate(
                        world,
                        bpos,
                        NetherBlocksHelper.block("betternether:betternether/basic/willow_bark")
                                .defaultBlockState()
                );

                if (random.nextInt(8) == 0) {
                    Block[] wallPlants = WALL_PLANTS.get();
                    state = wallPlants[random.nextInt(wallPlants.length)].defaultBlockState();
                    if (random.nextInt(8) == 0 && !context.BLOCKS.contains(bpos.north()) && world.isEmptyBlock(bpos.north()))
                        NetherBlocksHelper.setWithUpdate(
                                world,
                                bpos.north(),
                                state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                        );
                    if (random.nextInt(8) == 0 && !context.BLOCKS.contains(bpos.south()) && world.isEmptyBlock(bpos.south()))
                        NetherBlocksHelper.setWithUpdate(
                                world,
                                bpos.south(),
                                state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                        );
                    if (random.nextInt(8) == 0 && !context.BLOCKS.contains(bpos.east()) && world.isEmptyBlock(bpos.east()))
                        NetherBlocksHelper.setWithUpdate(
                                world,
                                bpos.east(),
                                state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
                        );
                    if (random.nextInt(8) == 0 && !context.BLOCKS.contains(bpos.west()) && world.isEmptyBlock(bpos.west()))
                        NetherBlocksHelper.setWithUpdate(
                                world,
                                bpos.west(),
                                state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
                        );
                }
            }
        }

        context.BLOCKS.clear();

        return true;
    }

    @Override
    protected boolean place(
            ServerLevelAccessor world,
            BlockPos pos,
            RandomSource random,
            NaturalTreeConfiguration config,
            int MAX_HEIGHT,
            StructureGeneratorThreadContext context
    ) {
        int length = NetherBlocksHelper.upRay(world, pos, 25 + 2);
        if (length >= 25)
            return super.place(world, pos, random, config, MAX_HEIGHT, context);

        return false;
    }


    @Override
    protected boolean isStructure(BlockState state) {
        return state.getBlock() == NetherBlocksHelper.block("betternether:betternether/rubeus_bark")
                || state.getBlock() == NetherBlocksHelper.block("betternether:betternether/rubeus_log");
    }

    @Override
    protected boolean isGround(BlockState state) {
        return NetherBlocksHelper.isNetherGround(state);
    }

    private void line(
            LevelAccessor world,
            int x1,
            int y1,
            int z1,
            int x2,
            int y2,
            int z2,
            int startY,
            StructureGeneratorThreadContext context
    ) {
        final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();

        int dx = x2 - x1;
        int dy = y2 - y1;
        int dz = z2 - z1;
        int mx = Math.max(Math.max(Math.abs(dx), Math.abs(dy)), Math.abs(dz));
        float fdx = (float) dx / mx;
        float fdy = (float) dy / mx;
        float fdz = (float) dz / mx;
        float px = x1;
        float py = y1;
        float pz = z1;

        BlockPos pos = POS.set(x1, y1, z1).immutable();
        context.BLOCKS.add(pos);

        pos = POS.set(x2, y2, z2).immutable();
        context.BLOCKS.add(pos);

        for (int i = 0; i < mx; i++) {
            px += fdx;
            py += fdy;
            pz += fdz;

            POS.set(Math.round(px), Math.round(py), Math.round(pz));
            double delta = POS.getY() - startY;
            sphere(POS, Mth.clamp(2.3 - Math.abs(delta) * (delta > 0 ? 0.1 : 0.3), 0.5, 2.3), context);
        }
    }

    private void sphere(BlockPos pos, double radius, StructureGeneratorThreadContext context) {
        int x1 = MHelper.floor(pos.getX() - radius);
        int y1 = MHelper.floor(pos.getY() - radius);
        int z1 = MHelper.floor(pos.getZ() - radius);
        int x2 = MHelper.floor(pos.getX() + radius + 1);
        int y2 = MHelper.floor(pos.getY() + radius + 1);
        int z2 = MHelper.floor(pos.getZ() + radius + 1);
        radius *= radius;

        for (int x = x1; x <= x2; x++) {
            int px2 = x - pos.getX();
            px2 *= px2;
            for (int z = z1; z <= z2; z++) {
                int pz2 = z - pos.getZ();
                pz2 *= pz2;
                for (int y = y1; y <= y2; y++) {
                    int py2 = y - pos.getY();
                    py2 *= py2;
                    if (px2 + pz2 + py2 <= radius) context.BLOCKS.add(new BlockPos(x, y, z));
                }
            }
        }
    }

    private void crown(
            LevelAccessor world,
            BlockPos pos,
            float radius,
            RandomSource random,
            BoundingBox bounds,
            boolean airOnly
    ) {
        final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();

        BlockState leaves = NetherBlocksHelper.block("betternether:betternether/willow_leaves").defaultBlockState().setValue(dev.eotp.core.dimension.ecology.BlocksHelper.NATURAL, false);
        BlockState vine = NetherBlocksHelper.block("betternether:betternether/willow_branch").defaultBlockState();
        float halfR = radius * 0.5F;
        float r2 = radius * radius;
        int start = (int) Math.floor(-radius);
        for (int cy = start; cy <= radius; cy++) {
            int cy2_out = cy * cy;
            float cy2_in = cy + halfR;
            cy2_in *= cy2_in;
            POS.setY((int) (pos.getY() + cy - halfR));
            for (int cx = start; cx <= radius; cx++) {
                int cx2 = cx * cx * 2;
                POS.setX(pos.getX() + cx);
                for (int cz = start; cz <= radius; cz++) {
                    int cz2 = cz * cz * 2;
                    if (cx2 + cy2_out + cz2 < r2 && cx2 + cy2_in + cz2 > r2) {
                        POS.setZ(pos.getZ() + cz);
                        if (airOnly ? world.getBlockState(POS).isAir() : world.getBlockState(POS).canBeReplaced()) {
                            // Branches need their supporting leaf first when a player grows the tree.
                            if (airOnly) NetherBlocksHelper.setWithUpdate(world, POS, leaves, bounds);
                            if (random.nextBoolean()) {
                                int length = NetherBlocksHelper.downRay(world, POS, 12);
                                if (length >= 3) {
                                    length = MHelper.randRange(3, length, random);
                                    for (int i = 1; i < length - 1; i++) {
                                        NetherBlocksHelper.setWithUpdate(world, POS.below(i), vine, bounds);
                                    }
                                    NetherBlocksHelper.setWithUpdate(
                                            world,
                                            POS.below(length - 1),
                                            vine.setValue(
                                                    dev.eotp.core.dimension.nether.BlockWillowBranch.SHAPE, dev.eotp.core.dimension.nether.BlockWillowBranch.SHAPE.getValue("end").orElseThrow()),
                                            bounds
                                    );
                                }
                            } else if (random.nextBoolean() && (airOnly
                                    ? world.getBlockState(POS.below()).isAir()
                                    : world.getBlockState(POS.below()).canBeReplaced())) {
                                NetherBlocksHelper.setWithUpdate(world, POS.below(), leaves, bounds);
                            }
                            if (!airOnly) NetherBlocksHelper.setWithUpdate(world, POS, leaves, bounds);
                        }
                    }
                }
            }
        }
    }

    public boolean grow(
            ServerLevelAccessor level,
            BlockPos pos,
            RandomSource random,
            NaturalTreeConfiguration configuration
    ) {
        return grow(
                level,
                pos,
                random,
                new NaturalTreeConfiguration(false, configuration.distance),
                new StructureGeneratorThreadContext()
        );
    }
}
