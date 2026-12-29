package dev.eotp.core.dimension.ecology.nether;
import dev.eotp.core.dimension.eden.MHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class JellyfishMushroomFeature extends ContextFeature<NoneFeatureConfiguration> {
    public JellyfishMushroomFeature() {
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
        if (world.isEmptyBlock(pos) && world.getBlockState(pos.below()).is(BlockTags.NYLIUM)) {
            grow(world, pos, random);
            return true;
        }
        return false;
    }

    public void grow(ServerLevelAccessor world, BlockPos pos, RandomSource random) {
        if (random.nextBoolean() && world.isEmptyBlock(pos.above()))
            growMedium(world, pos);
        else
            growSmall(world, pos);
    }

    public void growSmall(ServerLevelAccessor world, BlockPos pos) {
        Block down = world.getBlockState(pos.below()).getBlock();
        String visual = down == NetherBlocksHelper.block("betternether:betternether/basic/mushroom_grass")
                ? "normal"
                : down == NetherBlocksHelper.block("betternether:betternether/basic/sepia_mushroom_grass")
                        ? "sepia"
                        : "poor";
        NetherBlocksHelper.setWithUpdate(world, pos, NetherBlocksHelper.block("betternether:betternether/jellyfish_mushroom").defaultBlockState()
                                                                              .setValue(
                                                                                      NetherBlocksHelper.property(NetherBlocksHelper.block("betternether:betternether/jellyfish_mushroom"),"shape"),
                                                                                      "bottom"
                                                                              )
                                                                              .setValue(
                                                                                      dev.eotp.core.dimension.nether.BlockJellyfishMushroom.VISUAL, dev.eotp.core.dimension.nether.BlockJellyfishMushroom.VISUAL.getValue(visual).orElseThrow()));
    }

    public void growMedium(ServerLevelAccessor world, BlockPos pos) {
        Block down = world.getBlockState(pos.below()).getBlock();
        String visual = down == NetherBlocksHelper.block("betternether:betternether/basic/mushroom_grass")
                ? "normal"
                : down == NetherBlocksHelper.block("betternether:betternether/basic/sepia_mushroom_grass")
                        ? "sepia"
                        : "poor";
        NetherBlocksHelper.setWithUpdate(
                world,
                pos,
                NetherBlocksHelper.block("betternether:betternether/jellyfish_mushroom").defaultBlockState()
                                               .setValue(
                                                       NetherBlocksHelper.property(NetherBlocksHelper.block("betternether:betternether/jellyfish_mushroom"),"shape"),
                                                       "middle"
                                               )
                                               .setValue(dev.eotp.core.dimension.nether.BlockJellyfishMushroom.VISUAL, dev.eotp.core.dimension.nether.BlockJellyfishMushroom.VISUAL.getValue(visual).orElseThrow())
        );
        NetherBlocksHelper.setWithUpdate(
                world,
                pos.above(),
                NetherBlocksHelper.block("betternether:betternether/jellyfish_mushroom").defaultBlockState()
                                               .setValue(
                                                       NetherBlocksHelper.property(NetherBlocksHelper.block("betternether:betternether/jellyfish_mushroom"),"shape"),
                                                       "top"
                                               )
                                               .setValue(dev.eotp.core.dimension.nether.BlockJellyfishMushroom.VISUAL, dev.eotp.core.dimension.nether.BlockJellyfishMushroom.VISUAL.getValue(visual).orElseThrow())
        );
    }

    public boolean grow(
            ServerLevelAccessor level,
            BlockPos pos,
            RandomSource random,
            NoneFeatureConfiguration configuration
    ) {
        grow(level, pos, random);
        return true;
    }
}
