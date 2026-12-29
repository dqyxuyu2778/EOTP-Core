package dev.eotp.core.dimension.ecology.plants;

import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** These upstream scatterers remember a sampled state between their two callbacks. */
public final class ScatterWorker<C extends FeatureConfiguration> extends Feature<C> {
    private final ThreadLocal<Feature<C>> workers;
    public ScatterWorker(Codec<C> codec, Supplier<Feature<C>> create) {
        super(codec);
        workers = ThreadLocal.withInitial(create);
    }
    @Override public boolean place(FeaturePlaceContext<C> context) {
        return workers.get().place(context);
    }
}
