package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.*;
public final class ObsidianParticles {
    public static final ForkContent.RegistryGroup<ParticleType<?>> TYPES = ForkContent.create(Registries.PARTICLE_TYPE);
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> BLUE_DRIPPING_OBSIDIAN_TEAR = TYPES.register("betternether/blue_dripping_obsidian_tear", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> BLUE_FALLING_OBSIDIAN_TEAR = TYPES.register("betternether/blue_falling_obsidian_tear", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> BLUE_LANDING_OBSIDIAN_TEAR = TYPES.register("betternether/blue_landing_obsidian_tear", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> BLUE_DRIPPING_OBSIDIAN_WEEP = TYPES.register("betternether/blue_dripping_obsidian_weep", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> BLUE_FALLING_OBSIDIAN_WEEP = TYPES.register("betternether/blue_falling_obsidian_weep", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> BLUE_LANDING_OBSIDIAN_WEEP = TYPES.register("betternether/blue_landing_obsidian_weep", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> DRIPPING_OBSIDIAN_WEEP = TYPES.register("betternether/dripping_obsidian_weep", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> FALLING_OBSIDIAN_WEEP = TYPES.register("betternether/falling_obsidian_weep", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> LANDING_OBSIDIAN_WEEP = TYPES.register("betternether/landing_obsidian_weep", () -> new SimpleParticleType(false));
}
