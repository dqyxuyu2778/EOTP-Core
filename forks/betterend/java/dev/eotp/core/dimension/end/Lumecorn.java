package dev.eotp.core.dimension.end;


import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class Lumecorn extends net.minecraft.world.level.levelgen.feature.Feature<NoneFeatureConfiguration> {
    public Lumecorn() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featureConfig) {
        final RandomSource random = featureConfig.random();
        final BlockPos pos = featureConfig.origin();
        final WorldGenLevel world = featureConfig.level();
        if (!CrystalMountainBlocks.isEndStone(world.getBlockState(pos.below()))) return false;

        int height = random.nextIntBetweenInclusive(4, 7);
        MutableBlockPos mut = new MutableBlockPos().set(pos);
        for (int i = 1; i < height; i++) {
            mut.move(Direction.UP);
            if (!world.isEmptyBlock(mut)) {
                return false;
            }
        }
        mut.set(pos);
        BlockState topMiddle = EndMeadows.LUMECORN.get().defaultBlockState()
                                                 .setValue(LumecornBlock.SHAPE, LumecornBlock.Shape.LIGHT_TOP_MIDDLE);
        BlockState middle = EndMeadows.LUMECORN.get().defaultBlockState()
                                              .setValue(LumecornBlock.SHAPE, LumecornBlock.Shape.LIGHT_MIDDLE);
        BlockState bottom = EndMeadows.LUMECORN.get().defaultBlockState()
                                              .setValue(LumecornBlock.SHAPE, LumecornBlock.Shape.LIGHT_BOTTOM);
        BlockState top = EndMeadows.LUMECORN.get().defaultBlockState().setValue(LumecornBlock.SHAPE, LumecornBlock.Shape.LIGHT_TOP);
        if (height == 4) {
            placeSegment(
                    world,
                    mut,
                    EndMeadows.LUMECORN.get().defaultBlockState().setValue(LumecornBlock.SHAPE, LumecornBlock.Shape.BOTTOM_SMALL)
            );
            placeSegment(world, mut.move(Direction.UP), bottom);
            placeSegment(world, mut.move(Direction.UP), topMiddle);
            placeSegment(world, mut.move(Direction.UP), top);
            return true;
        }
        if (random.nextBoolean()) {
            placeSegment(
                    world,
                    mut,
                    EndMeadows.LUMECORN.get().defaultBlockState().setValue(LumecornBlock.SHAPE, LumecornBlock.Shape.BOTTOM_SMALL)
            );
        } else {
            placeSegment(
                    world,
                    mut,
                    EndMeadows.LUMECORN.get().defaultBlockState().setValue(LumecornBlock.SHAPE, LumecornBlock.Shape.BOTTOM_BIG)
            );
            placeSegment(
                    world,
                    mut.move(Direction.UP),
                    EndMeadows.LUMECORN.get().defaultBlockState().setValue(LumecornBlock.SHAPE, LumecornBlock.Shape.MIDDLE)
            );
            height--;
        }
        placeSegment(world, mut.move(Direction.UP), bottom);
        for (int i = 4; i < height; i++) {
            placeSegment(world, mut.move(Direction.UP), middle);
        }
        placeSegment(world, mut.move(Direction.UP), topMiddle);
        placeSegment(world, mut.move(Direction.UP), top);
        return true;
    }
    private static void placeSegment(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }
}
