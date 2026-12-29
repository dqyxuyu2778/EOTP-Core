package dev.eotp.core.dimension.ecology;
import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.particles.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
public final class EcologyAtmosphere {
    private static final ForkContent.RegistryGroup<SoundEvent> SOUNDS=ForkContent.create(Registries.SOUND_EVENT);
    private static final ForkContent.RegistryGroup<ParticleType<?>> PARTICLES=ForkContent.create(Registries.PARTICLE_TYPE);
    static { SOUNDS.register("betterend/ambient.amber_land", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/ambient.amber_land"))); }
    static { SOUNDS.register("betterend/ambient.blossoming_spires", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/ambient.blossoming_spires"))); }
    static { SOUNDS.register("betterend/ambient.caves", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/ambient.caves"))); }
    static { SOUNDS.register("betterend/ambient.chorus_forest", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/ambient.chorus_forest"))); }
    static { SOUNDS.register("betterend/ambient.foggy_mushroomland", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/ambient.foggy_mushroomland"))); }
    static { SOUNDS.register("betterend/ambient.megalake", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/ambient.megalake"))); }
    static { SOUNDS.register("betterend/ambient.megalake_grove", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/ambient.megalake_grove"))); }
    static { SOUNDS.register("betterend/ambient.sulphur_springs", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/ambient.sulphur_springs"))); }
    static { SOUNDS.register("betterend/ambient.umbra_valley", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/ambient.umbra_valley"))); }
    static { SOUNDS.register("betterend/ambient.umbrella_jungle", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/ambient.umbrella_jungle"))); }
    static { SOUNDS.register("betterend/music.caves", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/music.caves"))); }
    static { SOUNDS.register("betterend/music.dark", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/music.dark"))); }
    static { SOUNDS.register("betterend/music.ender_hollow", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/music.ender_hollow"))); }
    static { SOUNDS.register("betterend/music.forest", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/music.forest"))); }
    static { SOUNDS.register("betterend/music.openspace", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/music.openspace"))); }
    static { SOUNDS.register("betterend/music.water", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/music.water"))); }
    static { SOUNDS.register("betternether/ambient.gravel_desert", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betternether:betternether/ambient.gravel_desert"))); }
    static { SOUNDS.register("betternether/ambient.nether_jungle", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betternether:betternether/ambient.nether_jungle"))); }
    static { SOUNDS.register("betternether/ambient.swampland", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betternether:betternether/ambient.swampland"))); }
    static { SOUNDS.register("betternether/music.gloomwood", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betternether:betternether/music.gloomwood"))); }
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> AMBER_SPHERE=PARTICLES.register("betterend/amber_sphere", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> GLOWING_SPHERE=PARTICLES.register("betterend/glowing_sphere", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> JUNGLE_SPORE=PARTICLES.register("betterend/jungle_spore", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> SMARAGDANT_PARTICLE=PARTICLES.register("betterend/smaragdant_particle", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> SULPHUR_PARTICLE=PARTICLES.register("betterend/sulphur_particle", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PORTAL_SPHERE = PARTICLES.register("betterend/portal_sphere", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GEYSER = PARTICLES.register("betterend/geyser_particle", () -> new SimpleParticleType(false));
    public static void register(IEventBus bus) { SOUNDS.register(bus); PARTICLES.register(bus); dev.eotp.core.dimension.nether.ObsidianParticles.TYPES.register(bus); }
}
