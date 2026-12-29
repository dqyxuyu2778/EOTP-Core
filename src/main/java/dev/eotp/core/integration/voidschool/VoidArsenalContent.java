package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import com.mojang.serialization.MapCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class VoidArsenalContent {
    public static final int[] COLORS={0xf44336,0xff9800,0xffeb3b,0x4caf50,0x00e5ff,0x2979ff,0xa855f7};
    public static final int PORTAL_THEMES=23;
    private static final DeferredRegister<net.minecraft.world.effect.MobEffect> EFFECTS=DeferredRegister.create(Registries.MOB_EFFECT,EOTPCore.MOD_ID);
    public static final DeferredHolder<net.minecraft.world.effect.MobEffect,VoidArsenalSuspension> SUSPENSION=EFFECTS.register("void_arsenal_suspension",VoidArsenalSuspension::new);
    public static final DeferredHolder<net.minecraft.world.effect.MobEffect,net.minecraft.world.effect.MobEffect> SPIRIT_PAUSE =
        EFFECTS.register("trinity_spirit_pause",()->new net.minecraft.world.effect.MobEffect(net.minecraft.world.effect.MobEffectCategory.HARMFUL,0xffa7d9){});
    private static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(Registries.ENTITY_TYPE,EOTPCore.MOD_ID);
    public static final DeferredHolder<EntityType<?>,EntityType<StarfallImpact>> STARFALL =
        ENTITIES.register("abyss_starfall_impact", () -> EntityType.Builder.<StarfallImpact>of(StarfallImpact::new,MobCategory.MISC)
                .sized(.1f,.1f).fireImmune().noSave().noSummon().clientTrackingRange(10)
                .updateInterval(20).build("eotp_core:abyss_starfall_impact"));
    private static final DeferredRegister<net.minecraft.sounds.SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT,EOTPCore.MOD_ID);
    public static final DeferredHolder<net.minecraft.sounds.SoundEvent,net.minecraft.sounds.SoundEvent> STARFALL_THEME =
            SOUNDS.register("spell.abyss_starfall", () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(EOTPCore.id("spell.abyss_starfall")));
    public static final DeferredHolder<net.minecraft.sounds.SoundEvent,net.minecraft.sounds.SoundEvent> STARFALL_HIT =
            SOUNDS.register("spell.abyss_impact", () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(EOTPCore.id("spell.abyss_impact")));
    private static final DeferredRegister<ParticleType<?>> PARTICLES=DeferredRegister.create(Registries.PARTICLE_TYPE,EOTPCore.MOD_ID);
    public static final DeferredHolder<EntityType<?>,EntityType<TrinityImpact>> IMPACT = ENTITIES.register("trinity_impact",
            () -> EntityType.Builder.<TrinityImpact>of(TrinityImpact::new,MobCategory.MISC).sized(.2f,.2f)
                    .clientTrackingRange(8).updateInterval(1).build("eotp_core:trinity_impact"));
    public static final DeferredHolder<EntityType<?>,EntityType<VoidArsenalPortal>> PORTAL=ENTITIES.register("void_arsenal_portal",()->EntityType.Builder.<VoidArsenalPortal>of(VoidArsenalPortal::new,MobCategory.MISC).sized(1.4f,1.4f).clientTrackingRange(8).updateInterval(1).build("eotp_core:void_arsenal_portal"));
    public static final DeferredHolder<EntityType<?>,EntityType<VoidArsenalBlade>> BLADE=ENTITIES.register("void_arsenal_blade",()->EntityType.Builder.<VoidArsenalBlade>of(VoidArsenalBlade::new,MobCategory.MISC).sized(.35f,.35f).clientTrackingRange(8).updateInterval(1).build("eotp_core:void_arsenal_blade"));
    public static final DeferredHolder<EntityType<?>,EntityType<VoidArsenalEcho>> ECHO=ENTITIES.register("void_arsenal_echo",()->EntityType.Builder.<VoidArsenalEcho>of(VoidArsenalEcho::new,MobCategory.MISC).sized(4,4).clientTrackingRange(8).updateInterval(1).build("eotp_core:void_arsenal_echo"));
    public static final DeferredHolder<ParticleType<?>,ParticleType<ColorParticleOption>> ECHO_PARTICLE=colorParticle("void_arsenal_ender");
    public static final DeferredHolder<ParticleType<?>,ParticleType<ColorParticleOption>> IMPACT_PARTICLE = colorParticle("void_arsenal_impact");
    private static DeferredHolder<ParticleType<?>,ParticleType<ColorParticleOption>> colorParticle(String name) {
        return PARTICLES.register(name,()->new ParticleType<ColorParticleOption>(false){
        @Override public MapCodec<ColorParticleOption> codec(){return ColorParticleOption.codec(this);}
        @Override public StreamCodec<? super ByteBuf,ColorParticleOption> streamCodec(){return ColorParticleOption.streamCodec(this);}
        });
    }
    public static ColorParticleOption impactParticle(int index) {
        return ColorParticleOption.create(IMPACT_PARTICLE.get(), 0xff000000 | color(index));
    }
    public static int color(int index){return COLORS[Math.floorMod(index,COLORS.length)];}
    public static ColorParticleOption particle(int index){return ColorParticleOption.create(ECHO_PARTICLE.get(),0xff000000|color(index));}
    public static void register(IEventBus bus){SOUNDS.register(bus);ENTITIES.register(bus);PARTICLES.register(bus);EFFECTS.register(bus);bus.addListener(VoidArsenalHover::register);}
    private VoidArsenalContent(){}
}
