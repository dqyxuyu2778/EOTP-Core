package dev.eotp.core.dimension.ecology.nether;
import dev.eotp.core.dimension.eden.MHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.EnumMap;
import java.util.Map;

public class BigBrownMushroomFeature extends ContextFeature<NoneFeatureConfiguration> {
    private static final Map<String, BlockState> STATE_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    private static BlockState state(String shape) {
        return STATE_CACHE.computeIfAbsent(
                shape,
                s -> NetherBlocksHelper.block("betternether:betternether/brown_large_mushroom")
                        .defaultBlockState()
                        .setValue(dev.eotp.core.dimension.nether.BlockBrownLargeMushroom.SHAPE, dev.eotp.core.dimension.nether.BlockBrownLargeMushroom.SHAPE.getValue(s).orElseThrow())
        );
    }

    public BigBrownMushroomFeature() {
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
        int size = NetherBlocksHelper.blockCount(
                level,
                pos,
                Direction.UP,
                2 + random.nextInt(3),
                NetherBlocksHelper::isFree
        );
        if (size < 3) return false;

        boolean hasAir = true;
        for (int x = -1; x < 2; x++)
            for (int z = -1; z < 2; z++)
                hasAir = hasAir && level.isEmptyBlock(pos.above(size).offset(x, 0, z));

        if (hasAir) {
            NetherBlocksHelper.setWithoutUpdate(level, pos, state("bottom"));
            for (int y = 1; y < size; y++)
                NetherBlocksHelper.setWithoutUpdate(level, pos.above(y), state("middle"));
            pos = pos.above(size);
            NetherBlocksHelper.setWithUpdate(level, pos, state("top"));
            NetherBlocksHelper.setWithoutUpdate(level, pos.north(), state("side_n"));
            NetherBlocksHelper.setWithoutUpdate(level, pos.south(), state("side_s"));
            NetherBlocksHelper.setWithoutUpdate(level, pos.east(), state("side_e"));
            NetherBlocksHelper.setWithoutUpdate(level, pos.west(), state("side_w"));
            NetherBlocksHelper.setWithoutUpdate(level, pos.north().east(), state("corner_n"));
            NetherBlocksHelper.setWithoutUpdate(level, pos.north().west(), state("corner_w"));
            NetherBlocksHelper.setWithoutUpdate(level, pos.south().east(), state("corner_e"));
            NetherBlocksHelper.setWithoutUpdate(level, pos.south().west(), state("corner_s"));

            return true;
        }
        return false;
    }

}
