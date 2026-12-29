package dev.eotp.core.dimension.ecology.placement;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
public class SequenceFeature
extends Feature<SequenceFeatureConfig> {
    public SequenceFeature() {
        super(SequenceFeatureConfig.CODEC);
    }

    public boolean place(FeaturePlaceContext<SequenceFeatureConfig> featurePlaceContext) {
        return ((SequenceFeatureConfig)featurePlaceContext.config()).placeAll(featurePlaceContext);
    }
}

