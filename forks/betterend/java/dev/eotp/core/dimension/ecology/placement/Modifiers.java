package dev.eotp.core.dimension.ecology.placement;
import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.neoforged.neoforge.registries.*;
import net.neoforged.bus.api.IEventBus;
public final class Modifiers {
    private static final ForkContent.RegistryGroup<PlacementModifierType<?>> REG=ForkContent.create(Registries.PLACEMENT_MODIFIER_TYPE);
    static final DeferredHolder<PlacementModifierType<?>,PlacementModifierType<All>> ALL=REG.register("ecology/all",()->()->All.CODEC);
    static final DeferredHolder<PlacementModifierType<?>,PlacementModifierType<EveryLayer>> EVERYLAYER=REG.register("ecology/every_layer",()->()->EveryLayer.CODEC);
    static final DeferredHolder<PlacementModifierType<?>,PlacementModifierType<Extend>> EXTEND=REG.register("ecology/extend",()->()->Extend.CODEC);
    static final DeferredHolder<PlacementModifierType<?>,PlacementModifierType<ExtendXYZ>> EXTENDXYZ=REG.register("ecology/extend_xyz",()->()->ExtendXYZ.CODEC);
    static final DeferredHolder<PlacementModifierType<?>,PlacementModifierType<IsBasin>> ISBASIN=REG.register("ecology/is_basin",()->()->IsBasin.CODEC);
    static final DeferredHolder<PlacementModifierType<?>,PlacementModifierType<Stencil>> STENCIL=REG.register("ecology/stencil",()->()->Stencil.CODEC);
    static final DeferredHolder<PlacementModifierType<?>,PlacementModifierType<NoiseFilter>> NOISEFILTER=REG.register("ecology/noise_filter",()->()->NoiseFilter.CODEC);
    public static void register(IEventBus bus){REG.register(bus);}
}
