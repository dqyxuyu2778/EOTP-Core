package dev.eotp.core.dimension.ecology.nether;
import dev.eotp.core.dimension.eden.MHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.EnumMap;
import java.util.Map;

public class MushroomFirFeature extends ContextFeature<NoneFeatureConfiguration> {

    private static final Map<String, BlockState> STATE_CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    private static BlockState state(String shape) {
        return STATE_CACHE.computeIfAbsent(shape, s -> NetherBlocksHelper.block("betternether:betternether/mushroom_fir_trunk")
                                                                                    .defaultBlockState()
                                                                                    .setValue(dev.eotp.core.dimension.nether.BlockMushroomFir.SHAPE, dev.eotp.core.dimension.nether.BlockMushroomFir.SHAPE.getValue(s).orElseThrow()));
    }

    private static BlockState blueMycelium() {
        return NetherBlocksHelper.block("betternether:betternether/nether_mycelium").defaultBlockState().setValue(dev.eotp.core.dimension.nether.OldWoods.Mycelium.BLUE, true);
    }

    public MushroomFirFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    protected boolean place(
            ServerLevelAccessor level,
            BlockPos pos,
            RandomSource random,
            NoneFeatureConfiguration config,
            int MAX_HEIGHT,
            StructureGeneratorThreadContext context
    ) {
        if (!level.getBlockState(pos.below()).is(NetherBlocksHelper.MYCELIUM))
            return false;

        final float scale_factor = MAX_HEIGHT / 128.0f;

        if (level.getBlockState(pos.below()).getBlock() == NetherBlocksHelper.block("betternether:betternether/nether_mycelium")) {
            return grow(level, pos, random, scale_factor, context);
        }
        return false;
    }

    protected boolean grow(
            ServerLevelAccessor level,
            BlockPos pos,
            RandomSource random,
            float scale_factor,
            StructureGeneratorThreadContext context
    ) {
        final int RANDOM_BOUND = (int) (5 * scale_factor);
        int h = 3 + random.nextInt(RANDOM_BOUND);
        for (int y = 1; y < h; y++)
            if (!level.isEmptyBlock(pos.above(y))) {
                h = y;
                break;
            }
        if (h < 3)
            return false;

        NetherBlocksHelper.setWithUpdate(level, pos, state("bottom"));
        int h2 = (h + 1) >> 1;
        h += pos.getY();
        h2 += pos.getY();
        context.POS.set(pos);
        for (int y = pos.getY() + 1; y < h2; y++) {
            context.POS.setY(y);
            NetherBlocksHelper.setWithUpdate(level, context.POS, state("middle"));
        }
        for (int y = h2; y < h; y++) {
            context.POS.setY(y);
            NetherBlocksHelper.setWithUpdate(level, context.POS, state("top"));
        }
        int h3 = (h2 + h) >> 1;
        for (int y = h2 - 1; y < h3; y++) {
            context.POS.setY(y);
            BlockPos branch;
            if (random.nextBoolean()) {
                branch = context.POS.north();
                if (level.isEmptyBlock(branch))
                    NetherBlocksHelper.setWithUpdate(level, branch, state("side_big_s"));
            }
            if (random.nextBoolean()) {
                branch = context.POS.south();
                if (level.isEmptyBlock(branch))
                    NetherBlocksHelper.setWithUpdate(level, branch, state("side_big_n"));
            }
            if (random.nextBoolean()) {
                branch = context.POS.east();
                if (level.isEmptyBlock(branch))
                    NetherBlocksHelper.setWithUpdate(level, branch, state("side_big_w"));
            }
            if (random.nextBoolean()) {
                branch = context.POS.west();
                if (level.isEmptyBlock(branch))
                    NetherBlocksHelper.setWithUpdate(level, branch, state("side_big_e"));
            }
        }
        for (int y = h3; y < h; y++) {
            context.POS.setY(y);
            BlockPos branch;
            if (random.nextBoolean()) {
                branch = context.POS.north();
                if (level.isEmptyBlock(branch))
                    NetherBlocksHelper.setWithUpdate(level, branch, state("side_small_s"));
            }
            if (random.nextBoolean()) {
                branch = context.POS.south();
                if (level.isEmptyBlock(branch))
                    NetherBlocksHelper.setWithUpdate(level, branch, state("side_small_n"));
            }
            if (random.nextBoolean()) {
                branch = context.POS.east();
                if (level.isEmptyBlock(branch))
                    NetherBlocksHelper.setWithUpdate(level, branch, state("side_small_w"));
            }
            if (random.nextBoolean()) {
                branch = context.POS.west();
                if (level.isEmptyBlock(branch))
                    NetherBlocksHelper.setWithUpdate(level, branch, state("side_small_e"));

            }
        }
        context.POS.setY(h);
        if (level.isEmptyBlock(context.POS))
            NetherBlocksHelper.setWithUpdate(level, context.POS, state("end"));

        NetherBlocksHelper.cover(
                level,
                pos.below(),
                NetherBlocksHelper.block("betternether:betternether/nether_mycelium"),
                blueMycelium(),
                5,
                random
        );
        return true;
    }

    public boolean grow(
            ServerLevelAccessor level,
            BlockPos pos,
            RandomSource random,
            NoneFeatureConfiguration configuration
    ) {
        return grow(level, pos, random, 1, new StructureGeneratorThreadContext());
    }
}
