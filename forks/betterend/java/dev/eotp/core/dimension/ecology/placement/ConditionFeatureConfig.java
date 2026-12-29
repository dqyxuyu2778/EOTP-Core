package dev.eotp.core.dimension.ecology.placement;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import org.jetbrains.annotations.NotNull;

public class ConditionFeatureConfig
implements FeatureConfiguration {
    public static final Codec<ConditionFeatureConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(PlacementModifier.CODEC.fieldOf("filter").forGetter((ConditionFeatureConfig p) -> p.filter), PlacedFeature.CODEC.fieldOf("filter_pass").forGetter((ConditionFeatureConfig p) -> p.okFeature), PlacedFeature.CODEC.optionalFieldOf("filter_fail").forGetter((ConditionFeatureConfig p) -> p.failFeature)).apply(instance, ConditionFeatureConfig::new));
    public final PlacementModifier filter;
    public final Holder<PlacedFeature> okFeature;
    public final Optional<Holder<PlacedFeature>> failFeature;

    public ConditionFeatureConfig(@NotNull PlacementFilter filter, @NotNull Holder<PlacedFeature> okFeature) {
        this((PlacementModifier)filter, okFeature, Optional.empty());
    }

    public ConditionFeatureConfig(@NotNull PlacementFilter filter, @NotNull Holder<PlacedFeature> okFeature, @NotNull Holder<PlacedFeature> failFeature) {
        this((PlacementModifier)filter, okFeature, Optional.of(failFeature));
    }

    private ConditionFeatureConfig(@NotNull PlacementModifier filter, @NotNull Holder<PlacedFeature> okFeature, @NotNull Optional<Holder<PlacedFeature>> failFeature) {
        this.filter = filter;
        this.okFeature = okFeature;
        this.failFeature = failFeature;
    }
}

