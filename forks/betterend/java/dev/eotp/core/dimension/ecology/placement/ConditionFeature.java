package dev.eotp.core.dimension.ecology.placement;

import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
public class ConditionFeature
extends Feature<ConditionFeatureConfig> {
    public ConditionFeature() {
        super(ConditionFeatureConfig.CODEC);
    }

    public boolean place(FeaturePlaceContext<ConditionFeatureConfig> ctx) {
        Holder state;
        ConditionFeatureConfig cfg = (ConditionFeatureConfig)ctx.config();
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos pos = ctx.origin();
        PlacementContext c = new PlacementContext(level, ctx.chunkGenerator(), Optional.empty());
        Stream stream = cfg.filter.getPositions(c, ctx.random(), pos);
        Holder holder = state = stream.findFirst().isPresent() ? cfg.okFeature : (Holder)cfg.failFeature.orElse(null);
        if (state != null) {
            return ((PlacedFeature)state.value()).place(level, ctx.chunkGenerator(), random, pos);
        }
        return false;
    }
}

